# Bridge request signing

Bridge requests are authenticated separately from the local demo operator. Each node uses its own random secret (minimum 32 bytes), configured server-side as one `node-id=base64url-secret` entry in `UPI_BRIDGE_CREDENTIALS`. During rotation, configure both IDs temporarily, move the node to the new credential, then remove the old ID. Removing an ID revokes it on application restart; hot reload and self-service enrollment are not implemented.

## Signed values

Send `POST /api/bridge/ingest` with the exact UTF-8 JSON bytes to be signed, plus these headers:

- `X-Bridge-Node-Id`: configured credential ID.
- `X-Bridge-Timestamp`: current Unix time in seconds (accepted within 60 seconds).
- `X-Bridge-Nonce`: fresh random base64url/hex-safe value, at least 16 characters.
- `X-Hop-Count`: integer from 0 through 5.
- `X-Bridge-Signature`: unpadded base64url HMAC-SHA256.

The canonical text is seven newline-separated fields:

```text
POST
/api/bridge/ingest
<bridge-id>
<timestamp>
<nonce>
<hop-count>
<lowercase-hex SHA-256 of exact request-body bytes>
```

The bridge signs the UTF-8 canonical text with HMAC-SHA256 using its secret. The server validates the signature before atomically claiming the `(bridge ID, nonce)` in Redis for two minutes. Duplicate nonces are rejected. If Redis is unavailable, the endpoint returns HTTP 503; it does not fall back to process-local replay state.

## Python signing example

```python
import base64
import hashlib
import hmac
import json
import os
import secrets
import time

bridge_id = "bridge-west-01"
secret = base64.urlsafe_b64decode(os.environ["BRIDGE_SECRET_B64"])
body = json.dumps(packet, separators=(",", ":")).encode("utf-8")
timestamp = str(int(time.time()))
nonce = secrets.token_urlsafe(24)
hop_count = "2"
body_hash = hashlib.sha256(body).hexdigest()
canonical = "\n".join((
    "POST", "/api/bridge/ingest", bridge_id, timestamp, nonce, hop_count, body_hash
)).encode("utf-8")
signature = base64.urlsafe_b64encode(
    hmac.new(secret, canonical, hashlib.sha256).digest()
).decode("ascii").rstrip("=")

headers = {
    "Content-Type": "application/json",
    "X-Bridge-Node-Id": bridge_id,
    "X-Bridge-Timestamp": timestamp,
    "X-Bridge-Nonce": nonce,
    "X-Hop-Count": hop_count,
    "X-Bridge-Signature": signature,
}
```

Use a new nonce and recompute the signature for each retry. The payment packet remains independently protected by its signature, expiry, and idempotency controls.
