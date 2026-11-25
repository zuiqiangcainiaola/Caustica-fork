"""Write a replay job to an isolated, running Fabric client. Coordinates are player feet."""
import argparse, math
from pathlib import Path
parser=argparse.ArgumentParser()
parser.add_argument('instance',type=Path)
parser.add_argument('name')
parser.add_argument('site',choices='tower trees shore bridge wall coast sun'.split())
parser.add_argument('kind',choices='full slow micro still'.split())
parser.add_argument('--edge',type=int,default=384,choices=(0,192,384,768))
parser.add_argument('--center',type=float,help='observed crossing in world axis, replaces estimate')
parser.add_argument('--warm',action='store_true',help='Replay the flight with telemetry only.')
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
 center=cz+math.sqrt(max(0,args.edge**2-(cx-x)**2)) if args.edge else tz+132
 if args.center is not None:center=args.center
 if args.site=='shore':points.append((-27413,62,36316))
 if args.kind=='full':
  a,b=tz+35.5,tz+902.5
  aim(280,x,y,a,False)
  # Walk the camera aim around the same feature. Recompute at short intervals.
  for z0,z1 in [(a,b),(b,a)]:
   count=math.ceil(abs(z1-z0)/12)
   for i in range(1,count+1):aim(round(20*abs(z1-z0)/count/24),x,y,z0+(z1-z0)*i/count)
 elif args.kind=='slow':
  aim(280,x,y,center+18,False)
  for z in [center-18,center+18]:aim(180,x,y,z)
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
 for a,b in [(36548.5,36338.5),(36338.5,36548.5)]:
  for i in range(1,31):aim(9,-27400.5,94,a+(b-a)*i/30)
  aim(108,-27400.5,94,b)
else:
 points=[(-27664,156,36315)]
 # At fixed time 0, a 22-block lateral motion at this altitude crosses L2/L3.
 pose(260,-28042.5,113,36272.5,-90,89,False)
 for x in [-28079.5,-28042.5]:pose(185,x,113,36272.5,-90,89)
job=args.instance/'flight.txt'
if job.exists() or (args.instance/(args.name+'.tsv')).exists():raise SystemExit('existing job/output')
tmp=job.with_suffix('.tmp')
tmp.write_text('\n'.join([args.name,';'.join(' '.join(map(str,p)) for p in points),*poses])+'\n',encoding='ascii')
tmp.replace(job)
