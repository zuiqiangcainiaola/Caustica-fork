"""Write a replay job to an isolated, running Fabric client. Coordinates are player feet."""
import argparse, math
from pathlib import Path
from suite import TOWER_SURFACE
parser=argparse.ArgumentParser()
parser.add_argument('instance',type=Path)
parser.add_argument('name')
parser.add_argument('site',choices='tower trees shore bridge wall coast sun'.split())
parser.add_argument('kind',choices='full slow micro still'.split())
parser.add_argument('--edge',type=int,default=384,choices=(0,192,384,768))
parser.add_argument('--center',type=float,help='observed crossing in world axis, replaces estimate')
parser.add_argument('--span',type=int,default=18,help='Half-width in whole blocks of a slow crossing')
parser.add_argument('--raw-span',type=float,help='Keep every rendered frame within this many blocks of the boundary')
parser.add_argument('--warm',action='store_true',help='Replay the flight with telemetry only.')
parser.add_argument('--boundary-only',action='store_true',help='Keep coastal and sun PNGs around the historical crossings.')
args=parser.parse_args()
sites={'tower':(-27656,152,36316),'trees':(-27648,107,36348),'shore':(-27504,62,36316)}
points=[sites.get(args.site,sites['tower'])]
poses=[]
def pose(n,x,y,z,yaw,pitch,raw=True):
 poses.append(f"{n} {x:.4f} {y:.4f} {z:.4f} {yaw:.4f} {pitch:.4f} {'raw' if raw and not args.warm else 'skip'}")
def aim(n,x,y,z,raw=True,turn=0):
 tx,ty,tz=points[0];dx=tx+.5-x;dz=tz+.5-z
 pose(n,x,y,z,math.degrees(math.atan2(-dx,dz))+turn,math.degrees(math.atan2(y+1.62-ty-.5,math.hypot(dx,dz))),raw)
if args.site in sites:
 tx,ty,tz=points[0]
 x={'tower':-27680.5,'trees':-27636.5,'shore':-27490.5}[args.site]
 y={'tower':122,'trees':120,'shore':91}[args.site]
 cx=tx//64*64+32;cz=tz//64*64+32
 center=cz+math.sqrt(max(0,args.edge**2-(cx-x)**2)) if args.edge else tz+140
 if args.center is not None:center=args.center
 if args.site=='tower':points.extend(tuple(map(int,p.split())) for p in TOWER_SURFACE)
 if args.site=='shore':points.append((-27413,62,36316))
 if args.kind=='full':
  a,b=tz+35.5,tz+902.5
  aim(280,x,y,a,False)
  # Walk the camera aim around the same feature. Recompute at short intervals.
  for z0,z1 in [(a,b),(b,a)]:
   count=math.ceil(abs(z1-z0)/12)
   for i in range(1,count+1):aim(round(20*abs(z1-z0)/count/24),x,y,z0+(z1-z0)*i/count)
 elif args.kind=='slow':
  aim(280,x,y,center+args.span,False)
  band = args.span if args.raw_span is None else args.raw_span
  if not 0 < band <= args.span:parser.error('raw-span must be positive and within span')
  # Fixed one-block waypoints keep camera poses independent of the selected PNG window.
  for sign in [1,-1]:
   count=args.span*2
   for i in range(1,count+1):
    offset=sign*args.span*(1-2*i/count)
    z=center+offset
    observed=args.site=='tower' and args.edge==0 and any(abs(z-v)<=16 for v in (36432,36448,36512,36528))
    aim(5,x,y,z,abs(offset)<=band or observed)
   if args.edge==0:aim(160,x,y,center-sign*args.span)
 elif args.kind=='micro':
  aim(280,x,y,center+2,False)
  for off,turn in [(-2,0),(2,0),(-2,0),(2,0),(2,5),(2,-5),(2,0)]:aim(24,x,y,center+off,turn=turn)
  aim(125,x,y,center+2)
 else:aim(280,x,y,center,False);aim(5,x,y,center)
elif args.site=='bridge':
 points=[(-27278,64,36248),(-27388,64,36248),(-27542,64,36248)]
 pose(280,-27229.5,79,36277.5,111,9,False);pose(4,-27229.5,79,36277.5,111,9)
elif args.site=='wall':
 points=[sites['tower'],sites['trees']]
 pose(240,-27760.5,115,36435.5,-90,9,False)
 for n,z,a in [(60,36455.5,-86),(30,36455.5,-90),(60,36435.5,-90)]:pose(n,-27760.5,115,z,a,9)
elif args.site=='coast':
 points=[(-27413,62,36316),sites['shore']]
 aim(240,-27400.5,94,36548.5,False)
 for leg,(a,b) in enumerate([(36548.5,36338.5),(36338.5,36548.5)]):
  for i in range(1,31):
   elapsed=378*leg+(i-.5)*9
   near=any(abs(elapsed-mark)<=24 for mark in (48,246,418,502,604))
   aim(9,-27400.5,94,a+(b-a)*i/30,raw=near or not args.boundary_only)
  aim(108,-27400.5,94,b,raw=not args.boundary_only)
else:
 points=[(-27664,156,36315)]
 # At fixed time 0 the nominal boundary is near X=-28061.
 pose(260,-28042.5,113,36272.5,-90,89,False)
 for a,b in [(-28042.5,-28079.5),(-28079.5,-28042.5)]:
  for i in range(1,38):
   x=a+(b-a)*i/37
   pose(5,x,113,36272.5,-90,89,raw=abs(x+28061)<=10 or not args.boundary_only)
job=args.instance/'flight.txt'
if job.exists() or (args.instance/(args.name+'.tsv')).exists():raise SystemExit('existing job/output')
tmp=job.with_suffix('.tmp')
tmp.write_text('\n'.join([args.name,';'.join(' '.join(map(str,p)) for p in points),*poses])+'\n',encoding='ascii')
tmp.replace(job)
