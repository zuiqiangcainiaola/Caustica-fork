"""Generate the native view-3/view-8 material control and tower LOD flight inputs."""
import argparse
import json
import math
from pathlib import Path
from suite import Queue, TOWER, TOWER_SURFACE, tower_priority

BRIDGE_POINTS=('-27278 64 36248','-27388 64 36248','-27542 64 36248','-27388 69 36251','-27388 72 36250')


def pose(ticks, distance, raw):
    x, y, z = -27680.5, 122, 36316.5+distance
    yaw = math.degrees(math.atan2(-25, -distance))
    pitch = -math.degrees(math.atan2(152.5-y-1.62, math.hypot(25, distance)))
    return f'{ticks} {x} {y} {z} {yaw:.4f} {pitch:.4f} {"raw" if raw else "skip"}'


def flight(q, name, legs, kind='flight', reference='-27671 126 36402'):
    # The left and right panes actually seen on screen are in the Z section in front of TOWER.
    rows = [name, ';'.join((TOWER,reference,*TOWER_SURFACE))]
    for ticks, start, end, raw in legs:
        if start == end:
            rows.append(pose(ticks, end, raw))
            continue
        steps = max(1, round(abs(end-start)/2))
        for i in range(1,steps+1):
            duration = round(i*ticks/steps) - round((i-1)*ticks/steps)
            rows.append(pose(duration, start+(end-start)*i/steps, raw))
    q.add(name,kind,'\n'.join(rows))


def bridge(q):
    q.shot('mosaic-bridge', ['cmd time set 6000','distance 128','cmd tp @a -27229.5 79 36277.5 111 9',
           'wait 14',*[f'owner {p}' for p in BRIDGE_POINTS]])
    q.add('mosaic-bridge-source', 'flight', 'mosaic-bridge-source\n'+';'.join(BRIDGE_POINTS)+'\n'
          '40 -27229.5 79 36277.5 111 9 skip\n4 -27229.5 79 36277.5 111 9 raw')


def bridge_pass(q):
    # Look at the same recorded iron railing while passing both ownership rings in each direction.
    rows=['mosaic-bridge-pass',';'.join(BRIDGE_POINTS)]
    def position(x,ticks,mode):
        dx, dz = -27387.5-x,36251.5-36277.5
        yaw = math.degrees(math.atan2(-dx,dz))
        pitch = math.degrees(math.atan2(80.62-69.5,math.hypot(dx,dz)))
        rows.append(f'{ticks} {x:.1f} 79 36277.5 {yaw:.4f} {pitch:.4f} {mode}')
    near,far=-27349.5,-27141.5
    position(near,240,'skip')
    position(near,3,'raw')
    for a,b in ((near,far),(far,near)):
        for i in range(1,105):
            position(a+(b-a)*i/104,5,'raw')
        position(b,100,'raw')
    q.add('mosaic-bridge-pass','flight','\n'.join(rows))


def roof(q):
    # Carry A's sightline from the 256-chunk observer towards the actual carpet on the arm.
    tx,ty,tz=-27888.5,187.5,36332.5
    dx,dy,dz=tx+29120,ty-167.62,tz-36416
    scale=96/math.hypot(dx,dz)
    cx,cy,cz=tx-dx*scale,ty-dy*scale-1.62,tz-dz*scale
    points=('-27896 184 36328','-27889 186 36332','-27889 187 36332','-27880 187 36332')
    for name,y,yaw,pitch in [('aligned',cy,-90,4),('above',211,-93.88,16)]:
        q.shot('mosaic-roof-'+name,['cmd time set 6000','distance 128',
               f'cmd tp @a {cx:.4f} {y:.4f} {cz:.4f} {yaw} {pitch}','wait 18',*[f'owner {p}' for p in points]])


def generate(directory):
    for profile in ('terrain','light'):
        q = Queue(directory/profile)
        bridge(q)
        fixed = pose(1,96,False).split()[1:6]
        # Right foreground texture reference in this otherwise unmodified view. Both saves receive
        # the same vanilla blocks. Frozen Voxy ingestion is disabled in these copies.
        q.shot('mosaic-control', ['cmd time set 6000','distance 128','cmd tp @a '+' '.join(fixed),
               'wait 4','cmd fill -27672 125 36402 -27670 127 36402 minecraft:bookshelf',
               'wait 16',f'owner {TOWER}','owner -27671 126 36402',*[f'owner {p}' for p in TOWER_SURFACE]])
        if profile=='terrain':
            tower_priority(q)
        flight(q,'mosaic-near',[(100,96,96,False),(4,96,96,True),(165,96,30,True),
               (60,30,30,True),(480,30,222,True),(80,222,222,True),(480,222,30,True),(60,30,30,True)])
        bridge_pass(q)
        if profile=='terrain':
            roof(q)
            # Same roof, same camera axis, true colour and silhouette at settled camera distances.
            for distance in (148,192,248,320,384,480,656,768,896):
                camera = pose(1,distance,False).split()[1:6]
                board_z = int(36316.5+distance)-10
                board = f'-27671 126 {board_z}'
                q.shot(f'mosaic-steady-{distance}', ['cmd time set 6000','distance 128',
                       'cmd tp @a '+' '.join(camera),'wait 3',
                       f'cmd fill -27672 125 {board_z} -27670 127 {board_z} minecraft:bookshelf',
                       'wait 12',f'owner {TOWER}',f'owner {board}'])
                flight(q,f'mosaic-source-{distance}',[(80,distance,distance,False),(2,distance,distance,True)],
                       reference=board)
        (q.directory/'order.json').write_text(json.dumps(q.steps,indent=2),encoding='ascii')


if __name__=='__main__':
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('directory', type=Path)
    generate(parser.parse_args().directory)
