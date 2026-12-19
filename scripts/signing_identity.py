"""Rebuild the v1 Android identity in a private, short-lived directory."""
from datetime import datetime, timezone
import hashlib
import os
from pathlib import Path
import sys

from cryptography import x509
from cryptography.hazmat.primitives import hashes, serialization
from cryptography.hazmat.primitives.asymmetric import ec
from cryptography.x509.oid import NameOID


def create_identity(directory: Path) -> None:
    secret = os.environ.pop("SC_SIGNING", "")
    if len(secret) != 32 or not secret.isascii() or not secret.isprintable():
        raise SystemExit("SC_SIGNING must contain 32 random printable ASCII characters")
    # Stable domain and parameters. Changing any of these changes the signing identity.
    material = hashlib.scrypt(secret.encode("ascii"),
                              salt=b"Matchout/scprivacy/com.miui.scprivacy/android-signing/v1",
                              n=65536, r=8, p=1, maxmem=128 * 1024 * 1024, dklen=48)
    curve = ec.SECP256R1()
    scalar = 1 + int.from_bytes(material, "big") % (curve.group_order - 1)
    key = ec.derive_private_key(scalar, curve)
    name = x509.Name([x509.NameAttribute(NameOID.COMMON_NAME, "SCPrivacy")])
    public = key.public_key()
    point = public.public_bytes(serialization.Encoding.X962,
                                serialization.PublicFormat.UncompressedPoint)
    serial = int.from_bytes(hashlib.sha256(point).digest()[:19], "big") or 1
    # Android compares whole certificates. Dates, serial and self-signature must be stable.
    cert = (x509.CertificateBuilder().subject_name(name).issuer_name(name)
            .public_key(public).serial_number(serial)
            .not_valid_before(datetime(2025, 1, 1, tzinfo=timezone.utc))
            .not_valid_after(datetime(2125, 1, 1, tzinfo=timezone.utc))
            .sign(key, hashes.SHA256(), ecdsa_deterministic=True))
    pin = os.environ.get("SC_CERT_SHA256", "").strip().lower().replace(":", "")
    if pin and cert.fingerprint(hashes.SHA256()).hex() != pin:
        raise SystemExit("Certificate changed. Restore the original SC_SIGNING.")
    os.umask(0o077)
    (directory / "cert.der").write_bytes(cert.public_bytes(serialization.Encoding.DER))
    (directory / "key.pk8").write_bytes(key.private_bytes(
        serialization.Encoding.DER, serialization.PrivateFormat.PKCS8,
        serialization.NoEncryption()))


if __name__ == "__main__":
    create_identity(Path(sys.argv[1]))
