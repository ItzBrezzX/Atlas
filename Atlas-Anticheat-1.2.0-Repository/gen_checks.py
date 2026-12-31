import json, os
CATS = {
 "movement": ["Flight","Speed","Motion","NoFall","Timer","Step","Jesus","NoSlow","Strafe","Sprint","VClip","FastClimb","WallClimb","Elytra","BoatFly","EntityFlight","EntitySpeed","AntiLevitation","NoSaddle","Jump","GroundSpoof","Velocity","Phase","Predictive"],
 "combat": ["Reach","Killaura","Aim","AutoClicker","Criticals","FastBow","AutoBlock","KeepSprint","Hitbox","Angle","Improbable","AutoClickerStats","AimJerk"],
 "player": ["Scaffold","Tower","FastPlace","FastBreak","FastUse","GhostHand","AirPlace","Inventory","BadPackets","Invalid","Baritone","Composite"],
 "exploit": ["Brand","BookExploit","PayloadExploit","PacketFlood","Crasher"],
}
MATH = {"Predictive":"2-tick physics envelope + advantage accumulator","AutoClickerStats":"skew/kurtosis/entropy/autocorr","AimJerk":"rotation jerk/smoothing","Composite":"probability fusion + VL regression","Reach":"lag-comp AABB interpolation"}
os.makedirs("src/main/resources", exist_ok=True)
lines = ["checks:"]
codex = {"version":"1.2.0","checks":{}}
for cat, names in CATS.items():
    lines.append(f"  {cat}:")
    for n in names:
        setback = cat=="movement"
        punishable = n in ("Reach","Killaura","Composite","Crasher","Predictive","Flight","Speed","Phase","Velocity","NoFall","GroundSpoof","FastBreak","Timer","NoSlow")
        lines.append(f"    {n.lower()}: {{enabled: true, punishable: {str(punishable).lower()}, setback: {str(setback).lower()}, max-violations: 40, alert-interval: 3, dont-alert-until: 2, maximum-ping: 1500, minimum-tps: 17.0, discord-alert-interval: 5, buffer: {{max: 5, multiple: 0.6, decay: 0.3}}}}")
        codex["checks"][n] = {"category":cat,"math":MATH.get(n,"heuristic + buffer/decay"),"detects":n,"config":f"checks.{cat}.{n.lower()}"}
open("src/main/resources/checks.yml","w").write("\n".join(lines)+"\n")
open("src/main/resources/codex.json","w").write(json.dumps(codex, indent=2))
print("checks.yml + codex.json generated:", sum(len(v) for v in CATS.values()), "checks")
