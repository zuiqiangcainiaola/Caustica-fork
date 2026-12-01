"""Generate shared visual replays offline, or play them on an explicitly selected GPU slot."""
import argparse
import csv
import itertools
import json
import re
import shutil
import subprocess
import os
import sys
import tempfile
import time
from pathlib import Path

HERE = Path(__file__).resolve().parent
JAVA = Path('C:/Program Files/Java/jdk-25.0.2/bin/java.exe')
TOWER = '-27656 152 36316'
TOWER_SURFACE = ('-27658 152 36323','-27642 152 36331','-27630 152 36328',
                 '-27658 168 36328','-27660 136 36328','-27660 136 36327')
WATER = '-27413 62 36316'
BANK = '-27504 62 36316'
LEVELS = {'0': ('native', 'Voxy'), '192': ('L1','L2'), '384': ('L2','L3'), '768': ('L3','L4')}


class Queue:
    def __init__(self, directory):
        self.directory = directory
        self.directory.mkdir(parents=True, exist_ok=True)
        self.steps = []

    def add(self, name, kind, contents):
        filename = f'{len(self.steps)+1:02d}-{name}.{kind}'
        (self.directory / filename).write_text(contents.rstrip() + '\n', encoding='ascii')
        self.steps.append(filename)

    def shot(self, name, commands):
        self.add(name, 'commands', '\n'.join([*commands, f'shot {name}']))

    def flight(self, name, *args, video=False):
        with tempfile.TemporaryDirectory(dir=self.directory) as temp:
            flags = ['--warm'] if video else []
            subprocess.run([sys.executable, '-B', str(HERE/'route.py'), temp, name, *args, *flags], check=True)
            contents = (Path(temp)/'flight.txt').read_text()
        self.add(name, 'video' if video else 'flight', contents)


def tower_priority(q):
    q.shot('tower-inner-anchor', ['cmd time set 6000', 'distance 128', 'cmd tp @a -27680.5 122 36685.5 -176.2 -4',
                                  'wait 16', f'inspect {TOWER}', f'owner {TOWER}'])
    diagnostic = (HERE/'tower-traverse.txt').read_text().splitlines()
    # The expanded save can publish after arrival. Keep both stationary endpoints in the raw trace.
    for i in range(3, len(diagnostic)):
        diagnostic[i] = diagnostic[i].replace(' skip', ' raw')
    q.add('tower-traverse', 'flight', '\n'.join(diagnostic))


def make_terrain(q):
    tower_priority(q)
    q.shot('bridge', ['cmd time set 6000', 'distance 128',
                      'cmd tp @a -27229.5 79 36277.5 111 9', 'wait 22',
                      *[f'owner {x} 64 36248' for x in [-27278, -27388, -27542]]])
    for site in ('tower', 'trees', 'shore'):
        q.flight(f'{site}-warm', site, 'full', '--warm')
        q.flight(f'{site}-full', site, 'full', video=True)
        for edge, span in [(0, 110), (192, 48), (384, 48), (768, 56)]:
            q.flight(f'{site}-edge-{edge}', site, 'slow', '--edge', str(edge), '--span', str(span),
                     '--raw-span', '16')
    q.flight('tower-micro', 'tower', 'micro', '--edge', '384')


def make_light(q, installed):
    # Use exactly the same camera, clock, weather, receiver and settle time in both instances.
    cameras = {
        'inner': ('-27832.5 66 36504.5 -136.89', '-27856.5 153 36294.5 -90 89',
                  '-27877 121 36263 -27835 121 36325'),
        'outer': ('-27708.5 66 36744.5 -173.07', '-28056.5 113 36272.5 -90 89',
                  '-28077 81 36241 -28035 81 36303')
    }
    for site, (water, sun, deck) in cameras.items():
        radii = ([48] if site == 'inner' else [20, 48]) if installed else [None]
        for radius in radii:
            suffix = str(radius) if installed else 'off'
            setting = [f'distance {radius}'] if installed else []
            observe = [f'inspect {TOWER}', f'owner {TOWER}'] if installed else []
            for pitch, label in [(4, 'context'), (39, 'offscreen')]:
                q.shot(f'{site}-reflection-{label}-{suffix}',
                       ['cmd time set 6000', *setting, f'cmd tp @a {water} {pitch}',
                        'wait 18', *observe, *([f'ray water {TOWER}'] if installed and pitch == 39 else [])])
            ground = '-27856.5 122.01 36294.5' if site == 'inner' else '-28056.5 82.01 36272.5'
            q.shot(f'{site}-sun-{suffix}',
                   ['cmd time set 0', *setting, f'cmd tp @a {sun}', 'wait 4',
                    f'cmd fill {deck} minecraft:white_concrete', 'wait 18', *observe,
                    *([f'ray sun {ground}'] if installed else [])])
    if not installed:
        return
    for label, camera in [('coast-front', '-27234.5 126 36316.5 90 13'),
                          ('coast-oblique', '-27252.5 118 36392.5 88 13')]:
        q.shot(label, ['cmd time set 6000', 'distance 48', f'cmd tp @a {camera}', 'wait 20',
                       *[f'{op} {point}' for point in (WATER, BANK)
                         for op in ('inspect', 'owner', 'surface')]])
    q.flight('coast-pass', 'coast', 'full', video=True)
    q.flight('coast-raw', 'coast', 'full', '--boundary-only')
    q.flight('wall-pass', 'wall', 'full', video=True)
    q.shot('sun-dynamic-start', ['cmd time set 0', 'distance 48',
                                 'cmd tp @a -28042.5 113 36272.5 -90 89', 'wait 4',
                                 'cmd fill -28089 81 36241 -28020 81 36303 minecraft:white_concrete',
                                 'wait 18', f'owner {TOWER}'])
    q.flight('sun-pass', 'sun', 'full', video=True)
    q.flight('sun-raw', 'sun', 'full', '--boundary-only')


def generate(directory):
    for profile in ('terrain', 'light', 'off'):
        q = Queue(directory/profile)
        if profile == 'terrain':
            make_terrain(q)
        else:
            make_light(q, profile == 'light')
        (q.directory/'order.json').write_text(json.dumps(q.steps, indent=2), encoding='ascii')
        print(profile, len(q.steps), directory/profile)


def send(instance, filename, contents):
    path = instance/filename
    if path.exists():
        raise RuntimeError(f'Unconsumed command file: {path}')
    tmp = path.with_suffix('.next')
    tmp.write_text(contents, encoding='ascii')
    tmp.rename(path)


def wait_for(check, process, seconds, label):
    deadline = time.monotonic() + seconds
    while not check():
        if process.poll() is not None:
            raise RuntimeError(f'Client exited {process.returncode} while waiting for {label}')
        if time.monotonic() >= deadline:
            raise TimeoutError(f'Timed out waiting for {label}')
        time.sleep(0.5)


def png_done(path):
    try:
        if path.stat().st_size < 12:
            return False
        with path.open('rb') as image:
            image.seek(-12, 2)
            return image.read() == bytes.fromhex('0000000049454e44ae426082')
    except (FileNotFoundError, PermissionError):
        return False


def logged(reader, marker, process, seconds):
    partial = ''
    def read_marker():
        nonlocal partial
        lines = (partial + reader.read()).split('\n')
        partial = lines.pop()
        return any(line.rstrip('\r').endswith(marker) for line in lines)
    wait_for(read_marker, process, seconds, marker)


def take_shot(instance, name, commands, process):
    shot = instance/'screenshots'/f'{name}.png'
    if shot.exists():
        raise FileExistsError(shot)
    send(instance, 'queue.txt', '\n'.join([*commands, f'shot {name}'])+'\n')
    wait_for(lambda: png_done(shot), process, 150, name)


def source_label(row, edge, target):
    source = row[target]
    lod = re.search(r'\blod=(\d+)', source)
    if edge == '0' and (lod or source == 'voxy-fine'):
        return 'Voxy'
    return f'L{lod[1]}' if lod else source


def place_raw_windows(instance, edge, take, lines):
    site, threshold = edge.groups()
    reference = next((p for suffix in (take,'') for p in [instance/f'{site}-full{suffix}.tsv']
                      if p.is_file()), None)
    if reference is None:
        return
    with reference.open() as f:
        rows = list(csv.DictReader(f,delimiter='\t'))
    if not rows:
        return
    turn = max(range(len(rows)),key=lambda i:float(rows[i]['z']))
    near, far = LEVELS[threshold]
    crossings = {}
    targets = [k for k in rows[0] if re.fullmatch(r'-?\d+ -?\d+ -?\d+',k)]
    for direction, samples, expected in [('out',rows[:turn+1],(near,far)),('in',rows[turn:],(far,near))]:
        for a,b in zip(samples,samples[1:]):
            if any((source_label(a,threshold,k),source_label(b,threshold,k))==expected for k in targets):
                crossings.setdefault(direction,[]).append(float(b['z']))
    previous = float(lines[2].split()[3])
    positions = [float(line.split()[3]) for line in lines[2:]]
    low, high = min(positions), max(positions)
    for i in range(3,len(lines)):
        fields = lines[i].split()
        z = float(fields[3])
        centers = [c for c in crossings.get('out' if z>previous else 'in', [])
                   if low<=c<=high]
        if centers:
            # Keep a window at the slow-flight nominal point too: fast-flight publication can lag.
            if any(abs(z-c)<=16 for c in centers):
                fields[-1] = 'raw'
                lines[i] = ' '.join(fields)
        previous = z



def compact_crossings(rows, threshold, point, first_leg):
    """Find the actual published boundary on each half of a flight."""
    turning = min if first_leg == 'in' else max
    turn = turning(range(len(rows)), key=lambda i: float(rows[i]['z']))
    near, far = LEVELS[threshold]
    second_leg = 'out' if first_leg == 'in' else 'in'
    result = {}
    for direction, leg in ((first_leg, rows[:turn+1]), (second_leg, rows[turn:])):
        expected = (far, near) if direction == 'in' else (near, far)
        positions = []
        for i, (a, b) in enumerate(zip(leg, leg[1:]), 1):
            if (source_label(a, threshold, point), source_label(b, threshold, point)) != expected:
                continue
            around = leg[max(0, i-3):i+3]
            contiguous = len(around) == 6 and all(
                x['raw'] == 'true' and int(x['index']) == int(around[0]['index']) + k
                for k, x in enumerate(around))
            positions.append({'z': float(b['z']), 'frame': int(b['index']), 'six_consecutive_pngs': contiguous})
        result[direction] = positions
    return result


def compact_edge_poses(lines, centers, half_width):
    """Keep the authored nominal window for each direction without an applicable observation."""
    poses = [line.split() for line in lines[2:]]
    low, high = min(float(p[3]) for p in poses), max(float(p[3]) for p in poses)
    usable = {d: [z for z in a if low + half_width <= z <= high - half_width] for d, a in centers.items()}
    direction = None
    for i in range(1, len(poses)):
        previous, current = float(poses[i-1][3]), float(poses[i][3])
        if previous != current:
            direction = 'out' if current > previous else 'in'
        band = usable.get(direction, [])
        if band and previous != current:
            start, end = sorted((previous, current))
            poses[i][-1] = 'raw' if any(start <= z + half_width and end >= z - half_width for z in band) else 'skip'
    return lines[:2] + [' '.join(p) for p in poses]


def boundary_report(name, captured):
    edge = re.fullmatch(r'(tower|trees|shore)-edge-(0|192|384|768)', name)
    if not edge or len(captured) < 2:
        return []
    result = []
    turn = min(range(len(captured)), key=lambda i: float(captured[i]['z']))
    for target in captured[0]:
        if re.fullmatch(r'-?\d+ -?\d+ -?\d+',target):
            result.extend(point_report(captured,turn,target,edge[2]))
    return result


def point_report(captured,turn,target,threshold):
    result = []
    for direction, leg in [('in', captured[:turn+1]), ('out', captured[turn:])]:
        labels = [source_label(row,threshold,target) for row in leg]
        near, far = LEVELS[threshold]
        chain = [k for k, _ in itertools.groupby(labels)]
        expected = (far, near) if direction == 'in' else (near, far)
        hits = [i for i in range(1,len(leg)) if (labels[i-1],labels[i]) == expected]
        status = 'requested handoff not observed'
        if hits:
            pairs = [f"{leg[i-1]['index']}->{leg[i]['index']} at Z={float(leg[i]['z']):.2f}"
                     for i in hits if leg[i-1]['raw'] == leg[i]['raw'] == 'true'
                     and int(leg[i]['index']) == int(leg[i-1]['index'])+1]
            status = ('publication observed, PNG '+', '.join(pairs)) if pairs else (
                f"publication observed at Z={float(leg[hits[0]]['z']):.2f}, adjacent PNG pair missing")
        weights = [int(m[1]) for row in leg if (m := re.search(r'\bblend=(\d+)', row[target]))]
        detail = f' | blend {min(weights)}..{max(weights)}, {len(set(weights))} values' if weights else ''
        result.append(f'{direction} [{target}] {" -> ".join(chain)} | {status}{detail}')
    return result


def wallclock_legs(telemetry, poses):
    """Locate each directional leg in the main-camera samples, including multi-turn controls."""
    xyz = [[float(v) for v in row.split()[1:4]] for row in poses]
    axis = max((0,2),key=lambda i:max(p[i] for p in xyz)-min(p[i] for p in xyz))
    field = 'xyz'[axis]
    runs = []
    for i in range(1,len(xyz)):
        delta = xyz[i][axis]-xyz[i-1][axis]
        if not delta:
            continue
        direction = 1 if delta>0 else -1
        if runs and runs[-1][1] == i-1 and runs[-1][2] == direction:
            runs[-1][1]=i
        else:
            runs.append([i,i,direction])
    legs = []
    for first,last,direction in runs:
        origin = xyz[first-1][axis]
        length = abs(xyz[last][axis]-origin)
        samples = [r for r in telemetry if first-1<=int(r['leg'])<=last+2]
        if length<1 or not samples:
            continue
        movement = [direction*(float(r[field])-origin) for r in samples]
        extreme = max(movement)
        end = next(i for i,d in enumerate(movement) if d >= min(length, extreme)-.25)
        before = [i for i in range(end) if abs(movement[i])<=.25]
        if not before or extreme<length-1:
            legs.append({'status':'leg endpoint not observed','from':origin,'to':xyz[last][axis]})
            continue
        start = before[-1]
        seconds = (int(samples[end]['mono_ns'])-int(samples[start]['mono_ns']))/1e9
        blocks = abs(movement[end]-movement[start])
        legs.append({'axis':field,'first_frame':int(samples[start]['index']),'last_frame':int(samples[end]['index']),
                     'seconds':round(seconds,3),'blocks':round(blocks,3),'blocks_per_second':round(blocks/seconds,3)})
    return legs


class IncompleteCapture(RuntimeError):
    def __init__(self, name, reason, frame_count):
        super().__init__(f'{name} video incomplete: {reason}; {frame_count} original frames preserved')
        self.name = name
        self.reason = reason


def require_numbered_png_budget(reader, process, limit):
    reader.seek(0)
    logged(reader, f'FLIGHT NUMBERED PNG BYTES {limit}', process, 2)


def captured_pngs(instance, name, telemetry, process, *, bounded=False, batch_limit=0):
    stop_marker = instance/f'{name}.video-incomplete'
    incomplete = stop_marker.read_text(encoding='ascii').strip() if stop_marker.is_file() else None
    frames = [instance/'screenshots'/f"{name}-{int(row['index']):06}.png"
              for row in telemetry if row['raw'] == 'true']
    writes = None
    if bounded:
        receipt = instance/f'{name}.video-writes.json'
        try:
            wait_for(receipt.is_file, process, 30 if batch_limit else 180, f'confirmed PNG writes for {name}')
        except TimeoutError:
            if not batch_limit:
                raise
            incomplete = incomplete or 'video_png_write_receipt_timeout'
            frames = [frame for frame in frames if png_done(frame)]
        else:
            writes = json.loads(receipt.read_text(encoding='ascii'))
            if (writes['failed'] or writes['requested'] != len(frames) or writes['written'] != len(frames)
                    or (batch_limit and writes['peak_accounted_bytes'] > batch_limit)):
                incomplete = incomplete or 'video_png_write_failed'
                frames = [frame for frame in frames if png_done(frame)]
        if incomplete and not stop_marker.is_file():
            with stop_marker.open('x', encoding='ascii') as marker:
                marker.write(incomplete + '\n')
    return frames, writes, incomplete


def execute_step(instance, profile, step, process, output, take, radius, compact=False, recenter=None,
                 max_video_png=0, max_video_bytes=0, *, max_numbered_png_bytes=0):
    contents = step.read_text(encoding='ascii')
    lines = contents.splitlines()
    if step.suffix == '.commands':
        name = lines[-1].removeprefix('shot ') + take
        take_shot(instance, name, lines[:-1], process)
        return
    route = lines[0]
    name = route + take
    lines[0] = name
    edge = re.fullmatch(r'(tower|trees|shore)-edge-(0|192|384|768)',route)
    if edge and compact:
        site, threshold = edge.groups()
        point = lines[1].split(';')[0]
        reference = instance/f'{site}-full{take}.tsv'
        centers = recenter
        if centers is None and reference.is_file():
            with reference.open() as stream:
                rows = list(csv.DictReader(stream, delimiter=chr(9)))
            if rows and point in rows[0]:
                centers = {d: [x['z'] for x in seq]
                           for d, seq in compact_crossings(rows, threshold, point, 'out').items()}
        if centers:
            lines = compact_edge_poses(lines, centers, 8 if recenter is not None else 6)
    elif edge:
        place_raw_windows(instance, edge, take, lines)
    if step.suffix == '.video':
        # Also works with the telemetry-only .video files from previous queue generations.
        lines[2:] = [line.rsplit(' ',1)[0]+' video' for line in lines[2:]]
    contents = '\n'.join(lines)+'\n'
    tsv = instance/f'{name}.tsv'
    if tsv.exists():
        raise FileExistsError(tsv)
    capture_path = instance/f'{name}.capture.json'
    limits = {}
    if max_video_png:
        limits = {'max_video_png': max_video_png, 'max_video_bytes': max_video_bytes}
    if max_numbered_png_bytes:
        limits['max_numbered_png_bytes'] = max_numbered_png_bytes
    if limits:
        pending_capture = {'route': name, 'png': 0, 'complete': False, 'incomplete_reason': 'capture_pending', **limits}
        with capture_path.open('x', encoding='ascii') as pending_receipt:
            json.dump(pending_capture, pending_receipt)
    (instance/f'{name}.replay.txt').write_text(contents,encoding='ascii')
    # The server places the spectator at the first pose before local tick movement starts.
    camera = ' '.join(lines[2].split()[1:6])
    sun = route in ('sun-pass', 'sun-raw')
    commands = [f'cmd time set {0 if sun else 6000}', f'distance {radius}',
                f'cmd tp @a {camera}', 'wait 3']
    if sun:
        commands += ['cmd fill -28089 81 36241 -28020 81 36303 minecraft:white_concrete', 'wait 3']
    take_shot(instance, name+'-anchor', commands, process)
    ticks = sum(int(line.split()[0]) for line in lines[2:])
    send(instance, 'flight.txt', contents)
    logged(output, f'FLIGHT DONE {name}', process, ticks/20*4+150)
    with tsv.open() as rows:
        telemetry = list(csv.DictReader(rows, delimiter='\t'))
    frames, writes, incomplete = captured_pngs(instance, name, telemetry, process, bounded=bool(limits),
                                               batch_limit=max_numbered_png_bytes)
    if not telemetry and incomplete is None:
        raise RuntimeError(f'Empty telemetry in {tsv}')
    if not frames and incomplete is None and any(line.endswith((' raw',' video')) for line in lines[2:]):
        raise RuntimeError(f'No captured frames in {tsv}')
    pending = set(frames)
    def all_saved():
        pending.difference_update([f for f in pending if png_done(f)])
        return not pending
    wait_for(all_saved, process, 180, f'{len(frames)} PNGs for {name}')
    print(f'  {len(telemetry)} rendered, {len(frames)} complete PNGs', flush=True)
    coverage = boundary_report(route, telemetry)
    if coverage:
        report = '\n'.join(coverage)+'\n'
        (instance/f'{name}.coverage.txt').write_text(report, encoding='utf8')
        print(report, end='', flush=True)
    receipt = {'route': name, 'rendered': len(telemetry), 'png': len(frames),
               'continuous_video': step.suffix == '.video', 'complete': incomplete is None,
               'wallclock_legs': wallclock_legs(telemetry, lines[2:]), **limits}
    if writes is not None:
        receipt['video_writes'] = writes
    if incomplete is not None:
        receipt['incomplete_reason'] = incomplete
    if limits:
        settled = capture_path.with_suffix('.next')
        settled.write_text(json.dumps(receipt), encoding='ascii')
        settled.replace(capture_path)
    else:
        with capture_path.open('x', encoding='ascii') as completed:
            json.dump(receipt, completed)
    if incomplete is not None:
        raise IncompleteCapture(name, incomplete, len(frames))
    if edge and compact:
        observed = compact_crossings(telemetry, threshold, point, 'in')
        passed = {d: bool(hits) and all(h['six_consecutive_pngs'] for h in hits) for d, hits in observed.items()}
        (instance/f'{name}.continuity.json').write_text(
            json.dumps({'point': point, 'transitions': observed, 'both_directions_complete': all(passed.values())},
                       indent=2)+chr(10), encoding='utf8')
        # A fast-route boundary is a guide: use the measured slow crossing for a focused retry.
        if not all(passed.values()) and recenter is None and all(observed.values()):
            centers = {d: [h['z'] for h in hits] for d, hits in observed.items()}
            execute_step(instance, profile, step, process, output, take+'-focus-retry', radius, True, centers,
                         max_numbered_png_bytes=max_numbered_png_bytes)
        elif all(passed.values()) and site == 'tower':
            low = min(h['z'] for hits in observed.values() for h in hits)
            high = max(h['z'] for hits in observed.values() for h in hits)
            poses = [r.split()[1:6] for r in lines[2:]]
            for label, target_z in (('near', low-12), ('middle', (low+high)/2), ('far', high+12)):
                target = min(poses, key=lambda p: abs(float(p[2])-target_z))
                commands = [f'cmd time set 6000', f'distance {radius}', 'cmd tp @a '+' '.join(target),
                            'wait 6', f'owner {point}']
                take_shot(instance, f'{name}-hold-{label}', commands, process)


DEFAULT_PROBE = Path('D:/biancheng/game/Caustica-test-outputs/2026-11-26/bd81/build/voxy-visuals/visualflight.jar')


def run_session(directory, spec, first, last, take, radius=None, skip=(), probe=DEFAULT_PROBE, compact=False,
                max_video_png=0, max_video_bytes=0, *, max_numbered_png_bytes=0):
    profile, sep, location = spec.partition('=')
    if not sep or profile not in ('terrain', 'light', 'off'):
        raise ValueError('Expected terrain=INSTANCE, light=INSTANCE or off=INSTANCE')
    instance = Path(location).resolve()
    options = (instance/'options.txt').read_text(encoding='utf8')
    view = 8 if profile == 'terrain' else 3
    if radius is None:
        radius = 128 if profile == 'terrain' else 48
    mods = instance/'mods'
    installed = profile != 'off'
    if (not re.search(rf'^renderDistance:{view}$', options, re.M)
            or bool(list(mods.glob('voxy-*.jar'))) != installed
            or bool(list(mods.glob('sodium-*.jar'))) != installed
            or json.loads((instance/'config/voxy-config.json').read_text())['ingest_enabled']):
        raise ValueError(f'Instance settings or mods do not match profile {profile}: {instance}')
    if any((instance/f).exists() for f in ('flight.txt', 'queue.txt')):
        raise ValueError(f'Instance has pending work: {instance}')
    steps = [directory/profile/filename for filename in json.loads((directory/profile/'order.json').read_text())]
    names = [p.stem.split('-',1)[1] for p in steps]
    begin = names.index(first) if first else 0
    end = names.index(last)+1 if last else len(steps)
    if end <= begin:
        raise ValueError('Empty step range')
    if set(skip)-set(names):
        raise ValueError(f'Unknown step to skip in {profile}: {set(skip)-set(names)}')
    selected = [step for step in steps[begin:end] if step.stem.split('-',1)[1] not in skip]
    if max_video_png and (not installed or len(selected) != 1 or selected[0].suffix != '.video'):
        raise ValueError('A video PNG limit requires exactly one .video route with the visual probe')
    if max_numbered_png_bytes and (not installed or max_video_png):
        raise ValueError('A numbered PNG budget requires the visual probe and cannot be combined with video limits')
    if installed:
        shutil.copy2(probe, mods/'visualflight.jar')
    log = instance/time.strftime('suite-%Y%m%d-%H%M%S.log')
    with log.open('xb') as stdout:
        # The archived argument file contains the instance's original absolute --gameDir.
        args_file = instance/'launch.args'
        args = args_file.read_text(encoding='utf8').splitlines()
        old_root = args[args.index('"--gameDir"')+1].strip('"')
        if old_root != instance.as_posix():
            args_file.write_text('\n'.join(line.replace(old_root,instance.as_posix()) for line in args)+'\n',encoding='utf8')
        capture_args = []
        if max_video_png:
            capture_args = [f'-Dvisualflight.maxVideoPng={max_video_png}',
                            f'-Dvisualflight.maxVideoBytes={max_video_bytes}']
        elif max_numbered_png_bytes:
            capture_args = [f'-Dvisualflight.maxNumberedPngBytes={max_numbered_png_bytes}']
        process = subprocess.Popen([str(JAVA),f'-Djava.io.tmpdir={instance}',*capture_args,'@launch.args'], cwd=instance, stdout=stdout,
                                   stderr=subprocess.STDOUT, creationflags=subprocess.CREATE_NO_WINDOW, env={**os.environ, 'TMP':str(instance), 'TEMP':str(instance)})
        try:
            with log.open(encoding='utf8', errors='replace') as reader:
                logged(reader, 'P2 ready', process, 180)
                if max_video_png:
                    # An archived probe must not silently start a route with no cap.
                    reader.seek(0)
                    logged(reader, f'FLIGHT VIDEO PNG LIMIT {max_video_png} BYTES {max_video_bytes}', process, 2)
                elif max_numbered_png_bytes:
                    require_numbered_png_budget(reader, process, max_numbered_png_bytes)
                for step in selected:
                    print(f'{instance.name} {step.name}', flush=True)
                    execute_step(instance, profile, step, process, reader, take, radius, compact,
                                 max_video_png=max_video_png, max_video_bytes=max_video_bytes,
                                 max_numbered_png_bytes=max_numbered_png_bytes)
        finally:
            if process.poll() is None:
                wait_for(lambda: not (instance/'queue.txt').exists(), process, 30, 'command consumption')
                send(instance, 'queue.txt', 'exit\n')
                process.wait(timeout=120)
    if process.returncode:
        raise RuntimeError(f'Client exit {process.returncode}. See {log}')


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    sub = parser.add_subparsers(dest='action', required=True)
    make = sub.add_parser('make', help='Only write input queues. Does not launch Minecraft.')
    make.add_argument('directory', type=Path)
    enc = sub.add_parser('encode', help='Encode complete captured routes after the GPU session.')
    enc.add_argument('instances', type=Path, nargs='+')
    run = sub.add_parser('run', help='Run the selected independent instances serially.')
    run.add_argument('directory', type=Path)
    run.add_argument('sessions', nargs='+', metavar='PROFILE=INSTANCE')
    run.add_argument('--probe', type=Path, default=DEFAULT_PROBE, help='Trace companion to install in this instance.')
    run.add_argument('--compact-edges', action='store_true', help='Use actual flight telemetry to center consecutive PNG windows.')
    run.add_argument('--first', help='Start at this named step, inclusive.')
    run.add_argument('--last', help='End at this named step, inclusive.')
    run.add_argument('--take', help='Suffix for a repeat capture, e.g. r2. Keeps earlier evidence.')
    run.add_argument('--radius', type=int, help='Voxy distance in chunks during a flight.')
    run.add_argument('--skip', nargs='+', default=(), help='Leave out named steps already captured on this version.')
    run.add_argument('--max-video-png', type=int, help='Limit a single video route to this many 1080p PNGs.')
    run.add_argument('--max-video-bytes', type=int, help='Budget for numbered video PNGs, including in-flight writes.')
    run.add_argument('--max-numbered-png-bytes', type=int, help='Shared byte budget for all numbered PNGs in one client.')
    args = parser.parse_args()
    if args.action == 'make':
        generate(args.directory)
    elif args.action == 'encode':
        for instance in args.instances:
            for marker in sorted(instance.glob('*.capture.json')):
                completed = json.loads(marker.read_text())
                if completed['png'] and completed.get('complete', True):
                    subprocess.run([sys.executable, str(HERE/'encode.py'), str(instance), completed['route']], check=True)
    else:
        if args.take and not re.fullmatch(r'[A-Za-z0-9-]+',args.take):
            parser.error('Use letters, numbers or hyphens in --take')
        if args.max_video_png is not None and (args.max_video_png <= 0 or len(args.sessions) != 1):
            parser.error('--max-video-png requires a positive count and exactly one session')
        if args.max_video_bytes is not None and (not args.max_video_png or not 0 < args.max_video_bytes < 2**63):
            parser.error('--max-video-bytes requires --max-video-png and a positive signed 64-bit byte count')
        if args.max_numbered_png_bytes is not None and (not 0 < args.max_numbered_png_bytes < 2**63
                or len(args.sessions) != 1 or args.max_video_png is not None):
            parser.error('--max-numbered-png-bytes requires a positive byte count and one session without video limits')
        for session in args.sessions:
            run_session(args.directory, session, args.first, args.last, '-'+args.take if args.take else '',
                        args.radius, args.skip, args.probe, args.compact_edges,
                        args.max_video_png or 0, args.max_video_bytes or 0,
                        max_numbered_png_bytes=args.max_numbered_png_bytes or 0)
