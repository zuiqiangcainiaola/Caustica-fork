"""Time-stamp lossless skyline crops from the visible test client during a separate cold/hot run."""
from collections import deque
import csv
import ctypes
from pathlib import Path
import sys
import time

from PIL import ImageGrab
import psutil
import win32gui
import win32process

def main(pid, directory):
    ctypes.windll.user32.SetProcessDpiAwarenessContext(ctypes.c_void_p(-4))
    target = psutil.Process(pid)
    output = directory/"skyline"
    output.mkdir()
    seconds = 1/12
    buffer = deque(maxlen=24)
    phase = "waiting"
    with (directory/"client.log").open(encoding="utf-8",errors="replace") as log, (
            output/"frames.csv").open("w",newline="") as manifest:
        writer = csv.writer(manifest)
        writer.writerow(["file","phase","grab_start_unix_ns","grab_end_unix_ns","screen_left","screen_top"])
        def save(frame, mode):
            image,begin,end,left,top = frame
            name=f"{begin}.png"
            image.save(output/name,compress_level=1)
            writer.writerow([name,mode,begin,end,left,top])
        while target.is_running():
            before=time.perf_counter()
            for line in log.readlines():
                if "PERF " not in line: continue
                if " CONTROL " in line:
                    for frame in buffer: save(frame,"before-control")
                    buffer.clear()
                    phase="cold"
                if " START" in line: phase="flying"
                if " END " in line:
                    for frame in buffer: save(frame,"return")
                    buffer.clear()
                    phase="hot"
            hwnd=win32gui.GetForegroundWindow()
            if hwnd and win32process.GetWindowThreadProcessId(hwnd)[1]==pid:
                _,_,width,height=win32gui.GetClientRect(hwnd)
                if width==1920 and height==1080:
                    left,top=win32gui.ClientToScreen(hwnd,(0,0))
                    # Fixed FOV and eastward camera put all three selected landmarks in this band.
                    region=(left+490, top+300, left+1450, top+680)
                    begin=time.time_ns()
                    image=ImageGrab.grab(bbox=region, all_screens=True)
                    frame=image,begin,time.time_ns(),region[0],region[1]
                    if phase in ("cold","hot"): save(frame,phase)
                    else: buffer.append(frame)
            time.sleep(max(0,seconds-(time.perf_counter()-before)))

if __name__=="__main__":
    main(int(sys.argv[1]), Path(sys.argv[2]))
