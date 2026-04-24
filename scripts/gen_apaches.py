import random
import string
import requests
import argparse

# ===== CONFIG =====
ENVIRONMENTS = {
    "local": "http://localhost:8080/v1/apaches",
    "prod": "https://team4.cyber-parcel.de/v1/apaches"
}

TOKEN = "YOUR_BEARER_TOKEN"

N = 100   # number of apaches
M = 200   # max lockers per apache

HEADERS = {
    "Authorization": f"Bearer {TOKEN}",
    "Content-Type": "application/json"
}

# ===== HELPERS =====

def random_id(length=6):
    return ''.join(random.choices(string.ascii_uppercase + string.digits, k=length))

def random_accessibility():
    return random.choice(["NONE", "BOTTOM", "TOP"])

def random_working_model():
    return random.choice(["ROUND_THE_CLOCK", "HOURS"])

def random_dimensions():
    return {
        "height_mm": random.randint(100, 600),
        "width_mm": random.randint(100, 600),
        "depth_mm": random.randint(100, 600),
    }

def random_working_hours():
    days = random.sample(range(1, 8), k=random.randint(3, 7))
    result = []
    for d in days:
        open_hour = random.randint(6, 10)
        close_hour = random.randint(17, 23)
        result.append({
            "day_of_week": d,
            "open_time": f"{open_hour:02d}:00:00",
            "close_time": f"{close_hour:02d}:00:00"
        })
    return result

def random_lockers(max_count):
    count = random.randint(1, max_count)
    return [
        {
            "index": i,
            "dimensions": random_dimensions(),
            "accessibility": random_accessibility()
        }
        for i in range(count)
    ]

# ===== MAIN =====

def main():
    parser = argparse.ArgumentParser()
    parser.add_argument(
        "--env",
        choices=["local", "prod"],
        default="local",
        help="Target environment"
    )
    args = parser.parse_args()

    base_url = ENVIRONMENTS[args.env]

    for _ in range(N):
        apache_id = random_id()
        working_model = random_working_model()

        payload = {
            "apache_id": apache_id,
            "location": f"Location-{random.randint(1,100)}",
            "accessibility": random_accessibility(),
            "working_hours_model": working_model,
            "working_hours": [],
            "lockers": random_lockers(M)
        }

        if working_model == "HOURS":
            payload["working_hours"] = random_working_hours()

        response = requests.post(base_url, json=payload, headers=HEADERS)

        if response.status_code != 201:
            print(f"[{args.env}] Failed {apache_id}: {response.status_code} {response.text}\nPayload: {payload}")
        else:
            print(f"[{args.env}] Created {apache_id}")

if __name__ == "__main__":
    main()