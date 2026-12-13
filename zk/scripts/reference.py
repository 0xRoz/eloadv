"""Independent SHA-256 encoding and synthetic fixtures for the EloADV circuit."""

import argparse
import hashlib
import json
from pathlib import Path


CASES = {"authorized": (1, 1), "unconfirmed": (2, 0)}
MAX_PHONE = 100_000_000_000
SLOTS = 4


def fixture(case):
    number, authorized = CASES[case]
    return {
        "version": 1,
        "requestNonce": 1000 + number,
        "registrySalt": int.from_bytes(b"EloADV example R", "big"),
        "querySalt": int.from_bytes(b"Query example 01", "big") + authorized,
        "active": [1, 0, 1, 0],
        "channels": [1, 0, 3, 0],
        "query": number,
    }


def encode_unsigned(value, width):
    if not isinstance(value, int) or not 0 <= value < (1 << (width * 8)):
        raise ValueError(f"Value outside unsigned {width}-byte range")
    return value.to_bytes(width, "big")


def encode_phone(number):
    if not isinstance(number, int) or not 0 <= number < MAX_PHONE:
        raise ValueError("Phone must fit the 11-digit national encoding")
    return encode_unsigned(number, 5)


def digest_halves(payload):
    digest = hashlib.sha256(payload).digest()
    return [int.from_bytes(digest[:16], "big"), int.from_bytes(digest[16:], "big")]


def public_signals(values):
    version = encode_unsigned(values["version"], 4)
    nonce = encode_unsigned(values["requestNonce"], 8)
    registry_salt = encode_unsigned(values["registrySalt"], 16)
    query_salt = encode_unsigned(values["querySalt"], 16)
    phone = values["query"]
    query = encode_phone(phone)
    if phone == 0:
        raise ValueError("Query cannot use the padding value")

    active, channels = values["active"], values["channels"]
    if len(active) != SLOTS or len(channels) != SLOTS:
        raise ValueError("Registry must contain four slots")

    authorized = False
    registry = bytearray(b"ELOR" + version + registry_salt)
    for flag, number in zip(active, channels):
        if flag not in (0, 1) or (number == 0) != (flag == 0):
            raise ValueError("Active slots require a number and inactive slots require zero")
        registry.extend(encode_unsigned(flag, 1) + encode_phone(number))
        authorized = authorized or (flag == 1 and number == phone)

    query_commitment = b"ELOQ" + version + nonce + query_salt + query
    signals = [int(authorized), *digest_halves(registry), *digest_halves(query_commitment)]
    return [str(number) for number in (*signals, values["version"], values["requestNonce"])]


def snark_input(values):
    return {
        name: [str(number) for number in value] if isinstance(value, list) else str(value)
        for name, value in values.items()
    }


def main():
    parser = argparse.ArgumentParser()
    commands = parser.add_subparsers(dest="command", required=True)
    write = commands.add_parser("fixture")
    write.add_argument("case", choices=CASES)
    check = commands.add_parser("check")
    check.add_argument("case", choices=CASES)
    check.add_argument("public_json", type=Path)
    args = parser.parse_args()
    values = fixture(args.case)

    if args.command == "fixture":
        print(json.dumps(snark_input(values), indent=2))
        return

    actual = json.loads(args.public_json.read_text())
    expected = public_signals(values)
    if actual != expected:
        raise SystemExit(f"{args.case}: public signals differ from the independent SHA-256 reference")
    print(f"{args.case}: 7 public signals match the SHA-256 reference")


if __name__ == "__main__":
    main()
