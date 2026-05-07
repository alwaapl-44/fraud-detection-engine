"""
Process Daikibo telemetry data:
- Compute "Unhealthy" measure: 10 minutes of downtime per unhealthy message
- Aggregate downtime per factory and per device type
- Output JSON for the dashboard
"""
import json
from collections import defaultdict

SRC = r"C:\Users\7aafa\Downloads\daikibo-telemetry-data.json\daikibo-telemetry-data.json"
OUT = r"C:\Users\7aafa\Downloads\fraude engine\.claude\worktrees\wizardly-elion-20223c\dashboard\data.json"

FACTORY_NAMES = {
    "daikibo-factory-meiyo":   "Meiyo (Tokyo)",
    "daikibo-factory-seiko":   "Seiko (Osaka)",
    "daikibo-berlin":          "Berlin",
    "daikibo-shenzhen":        "Shenzhen",
}

print("Loading JSON...")
with open(SRC, "r", encoding="utf-8") as f:
    rows = json.load(f)
print(f"Records: {len(rows):,}")

# Counts
factory_dt        = defaultdict(int)         # factory -> minutes of downtime
device_dt         = defaultdict(int)         # device type -> minutes
factory_device_dt = defaultdict(lambda: defaultdict(int))  # factory -> device -> minutes
factory_total_msgs = defaultdict(int)
factory_unhealthy  = defaultdict(int)
status_breakdown  = defaultdict(int)
unique_devices    = set()

for r in rows:
    factory = r["location"]["factory"]
    dtype   = r["deviceType"]
    status  = r["data"]["status"]
    factory_total_msgs[factory] += 1
    status_breakdown[status]    += 1
    unique_devices.add(r["deviceID"])
    if status != "healthy":
        factory_dt[factory] += 10
        device_dt[dtype]    += 10
        factory_device_dt[factory][dtype] += 10
        factory_unhealthy[factory] += 1

# Pretty-name the factories
factory_dt_named = {FACTORY_NAMES[k]: v for k, v in factory_dt.items()}
factory_device_named = {
    FACTORY_NAMES[fk]: dict(dv) for fk, dv in factory_device_dt.items()
}

# Sort device types globally for stable order
all_device_types = sorted(device_dt.keys(), key=lambda d: -device_dt[d])

# Worst factory
worst_factory = max(factory_dt_named.items(), key=lambda kv: kv[1])
total_dt_min  = sum(factory_dt_named.values())
total_msgs    = sum(factory_total_msgs.values())
total_unhealthy = sum(factory_unhealthy.values())
uptime_pct = (1 - total_unhealthy / total_msgs) * 100 if total_msgs else 0

out = {
    "factory_downtime_minutes":         factory_dt_named,
    "device_downtime_minutes_total":    dict(device_dt),
    "factory_device_downtime_minutes":  factory_device_named,
    "all_device_types":                 all_device_types,
    "worst_factory":                    {"name": worst_factory[0], "minutes": worst_factory[1]},
    "totals": {
        "total_messages":       total_msgs,
        "total_unhealthy":      total_unhealthy,
        "total_downtime_min":   total_dt_min,
        "total_downtime_hours": round(total_dt_min / 60, 1),
        "uptime_pct":           round(uptime_pct, 2),
        "unique_devices":       len(unique_devices),
    },
    "status_breakdown": dict(status_breakdown),
}

with open(OUT, "w", encoding="utf-8") as f:
    json.dump(out, f, indent=2)

print(json.dumps(out, indent=2))
print(f"\nWritten to {OUT}")
