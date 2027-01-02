"""Mesures reelles facultatives, apres demarrage. Aucun resultat predefini."""
import argparse,concurrent.futures,json,math,os,time
from urllib.request import Request,urlopen
p=argparse.ArgumentParser()
p.add_argument('--url',default='http://localhost:9000/api/declarations')
p.add_argument('--requests',type=int,default=100)
p.add_argument('--workers',type=int,default=10)
p.add_argument('--output',default='performance.local.json')
a=p.parse_args()
token=os.environ.get('LOSTLOOP_TOKEN')
if not token:raise SystemExit('Definir LOSTLOOP_TOKEN avec un JWT utilisateur valide avant la mesure.')
def measure(_):
    start=time.perf_counter()
    try:
        with urlopen(Request(a.url,headers={'Authorization':'Bearer '+token}),timeout=5) as r:
            r.read();status=r.status
    except Exception:status=0
    return {'status':status,'seconds':time.perf_counter()-start}
with concurrent.futures.ThreadPoolExecutor(max_workers=a.workers) as pool:results=list(pool.map(measure,range(a.requests)))
latencies=sorted(r['seconds'] for r in results)
report={'requests':a.requests,'concurrent_workers':a.workers,'successes':sum(r['status']==200 for r in results),
        'p95_seconds':latencies[max(0,math.ceil(.95*len(latencies))-1)],'reads_under_one_second':sum(r['status']==200 and r['seconds']<1 for r in results),
        'measurements':results}
with open(a.output,'w') as f:json.dump(report,f,indent=2)
print(json.dumps({k:v for k,v in report.items() if k!='measurements'},indent=2))
