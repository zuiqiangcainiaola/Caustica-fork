"""Capture only the selected Java game's window for the full-speed pass."""
import ctypes
from ctypes import wintypes
from contextlib import contextmanager
import json
import subprocess
import time

from PIL import Image, ImageChops, ImageStat

FFMPEG = 'E:/软件/剪映/JianyingPro/11.0.0.14274/ffmpeg.exe'


def window_title(pid):
    user = ctypes.WinDLL('user32', use_last_error=True)
    user.SetProcessDPIAware()
    matches = []
    callback = ctypes.WINFUNCTYPE(wintypes.BOOL, wintypes.HWND, wintypes.LPARAM)
    user.EnumWindows.argtypes = [callback, wintypes.LPARAM]
    user.FindWindowW.argtypes = [wintypes.LPCWSTR, wintypes.LPCWSTR]
    user.FindWindowW.restype = wintypes.HWND
    user.GetWindowThreadProcessId.argtypes = [wintypes.HWND, ctypes.POINTER(wintypes.DWORD)]
    user.GetWindowTextW.argtypes = [wintypes.HWND, wintypes.LPWSTR, ctypes.c_int]
    user.IsWindowVisible.argtypes = [wintypes.HWND]
    user.IsIconic.argtypes = [wintypes.HWND]
    @callback
    def visit(hwnd, _):
        owner = wintypes.DWORD()
        user.GetWindowThreadProcessId(hwnd, ctypes.byref(owner))
        if owner.value == pid and user.IsWindowVisible(hwnd) and not user.IsIconic(hwnd):
            title = ctypes.create_unicode_buffer(1024)
            user.GetWindowTextW(hwnd, title, len(title))
            if 'minecraft' in title.value.lower() and user.FindWindowW(None, title.value) == hwnd:
                matches.append(title.value)
        return True
    user.EnumWindows(visit, 0)
    if len(matches) != 1:
        raise RuntimeError(f'Could not select one visible Minecraft window belonging to PID {pid}: {matches}')
    return matches[0]


def check_preview(anchor, preview):
    with Image.open(anchor) as a, Image.open(preview) as b:
        if a.size != b.size or b.size != (1920, 1080):
            raise RuntimeError(f'Capture size {b.size}; game output {a.size}')
        low_a, low_b = [im.convert('RGB').resize((24, 14), Image.Resampling.BOX) for im in (a, b)]
        delta = ImageStat.Stat(ImageChops.difference(low_a, low_b)).mean
        if sum(delta)/3 > 36:
            raise RuntimeError(f'Window capture differs from the game anchor; compare {anchor} and {preview}')
        return [round(c, 1) for c in delta]


@contextmanager
def record(instance, name, game, png_done):
    title = window_title(game.pid)
    movie = instance/f'{name}-wallclock.mp4'
    preview = instance/f'{name}-window.png'
    anchor = instance/'screenshots'/f'{name}-anchor.png'
    cmd = [FFMPEG, '-hide_banner', '-loglevel', 'warning', '-n', '-f', 'gdigrab',
           '-use_wallclock_as_timestamps', '1', '-framerate', '30', '-draw_mouse', '0',
           '-i', f'title={title}', '-map', '0:v', '-frames:v', '1', '-threads', '1', str(preview),
           '-map', '0:v', '-an', '-vsync', 'vfr', '-c:v', 'mpeg4', '-q:v', '3',
           '-threads', '2', '-pix_fmt', 'yuv420p', str(movie)]
    timing = {'game_pid': game.pid, 'title': title, 'capture_requested_ns': time.monotonic_ns()}
    with (instance/f'{name}-ffmpeg.log').open('xb') as log:
        ff = subprocess.Popen(cmd, stdin=subprocess.PIPE, stdout=log, stderr=log,
                              creationflags=subprocess.CREATE_NO_WINDOW)
        try:
            timeout = time.monotonic()+30
            while not png_done(preview):
                if ff.poll() is not None or time.monotonic() >= timeout:
                    raise RuntimeError(f'Capture did not produce a preview; see {log.name}')
                time.sleep(.2)
            timing['anchor_mean_rgb_error'] = check_preview(anchor, preview)
            timing['flight_submit_ns'] = time.monotonic_ns()
            yield
            timing['flight_done_observed_ns'] = time.monotonic_ns()
            if ff.poll() is not None:
                raise RuntimeError(f'Recorder exited during the flight; see {log.name}')
        finally:
            if ff.poll() is None:
                try:
                    ff.communicate(b'q\n', timeout=30)
                except subprocess.TimeoutExpired:
                    ff.terminate()
                    ff.wait(timeout=10)
                    raise RuntimeError(f'Recorder did not finalize {movie}')
            timing['recorder_exit'] = ff.returncode
            timing['recorder_stopped_ns'] = time.monotonic_ns()
            (instance/f'{name}-recording.json').write_text(json.dumps(timing, indent=2), encoding='utf8')
        if ff.returncode:
            raise RuntimeError(f'FFmpeg exit {ff.returncode}; see {log.name}')
