# Authoritative 10-Service GATT Inventory — Run 3 (`FireOSBle`)

- **Timestamp**: `2026-12-26 20:35:46`–`20:35:48` (IST)
- **Android Host**: `124c3bf00603` (Redmi 10 Prime `22011119TI`, Android 13 / SDK 33)
- **App Package**: `com.fireos.ble.prototype` (`v0.1.0-readonly`, commit `b6d69e2`, `PID 19031`)
- **Target Watch**: Faulty `FireBoltt 162` (`E5:4B:CC:30:84:85`)
- **Coexistence (`dumpsys bluetooth_manager` → `GATT Client Map`)**: `4` concurrent GATT clients active (`appId=8` `com.crrepa.band.dafit`, `appId=9` & `10` `no.nordicsemi.android.mcp`, `appId=11` `com.fireos.ble.prototype`)

---

## 1. Raw `FireOSBle` Discovery & Read Telemetry (`PID 19031`)

```text
12-26 20:35:46.908 19031 19031 D BluetoothGatt: connect() - device: E5:4B:CC:30:84:85, auto: false
12-26 20:35:47.003 19031 19048 D BluetoothGatt: onClientConnectionState() - status=0 clientIf=11 device=E5:4B:CC:30:84:85
12-26 20:35:47.040 19031 19048 D BluetoothGatt: onSearchComplete() = Device=E5:4B:CC:30:84:85 Status=0
12-26 20:35:47.041 19031 19048 I FireOSBle: SVC[0] uuid=00001801-0000-1000-8000-00805f9b34fb type=0
12-26 20:35:47.048 19031 19048 I FireOSBle:   CHR uuid=00002a05-0000-1000-8000-00805f9b34fb props=[INDICATE] descs=[00002902-0000-1000-8000-00805f9b34fb]
12-26 20:35:47.048 19031 19048 I FireOSBle:   CHR uuid=00002b3a-0000-1000-8000-00805f9b34fb props=[READ] descs=[]
12-26 20:35:47.048 19031 19048 I FireOSBle: SVC[1] uuid=00001800-0000-1000-8000-00805f9b34fb type=0
12-26 20:35:47.048 19031 19048 I FireOSBle:   CHR uuid=00002a00-0000-1000-8000-00805f9b34fb props=[READ] descs=[]
12-26 20:35:47.049 19031 19048 I FireOSBle:   CHR uuid=00002a01-0000-1000-8000-00805f9b34fb props=[READ] descs=[]
12-26 20:35:47.049 19031 19048 I FireOSBle:   CHR uuid=00002a04-0000-1000-8000-00805f9b34fb props=[READ] descs=[]
12-26 20:35:47.049 19031 19048 I FireOSBle:   CHR uuid=00002aa6-0000-1000-8000-00805f9b34fb props=[READ] descs=[]
12-26 20:35:47.049 19031 19048 I FireOSBle: SVC[2] uuid=000001ff-3c17-d293-8e48-14fe2e4da212 type=0
12-26 20:35:47.049 19031 19048 I FireOSBle:   CHR uuid=0000ff02-0000-1000-8000-00805f9b34fb props=[WRITE] descs=[]
12-26 20:35:47.049 19031 19048 I FireOSBle:   CHR uuid=0000ff03-0000-1000-8000-00805f9b34fb props=[NOTIFY] descs=[00002902-0000-1000-8000-00805f9b34fb]
12-26 20:35:47.049 19031 19048 I FireOSBle:   CHR uuid=0000ff04-0000-1000-8000-00805f9b34fb props=[READ, WRITE] descs=[]
12-26 20:35:47.049 19031 19048 I FireOSBle: SVC[3] uuid=0000180f-0000-1000-8000-00805f9b34fb type=0
12-26 20:35:47.049 19031 19048 I FireOSBle:   CHR uuid=00002a19-0000-1000-8000-00805f9b34fb props=[READ, NOTIFY] descs=[00002902-0000-1000-8000-00805f9b34fb]
12-26 20:35:47.049 19031 19048 I FireOSBle: SVC[4] uuid=0000180a-0000-1000-8000-00805f9b34fb type=0
12-26 20:35:47.049 19031 19048 I FireOSBle:   CHR uuid=00002a29-0000-1000-8000-00805f9b34fb props=[READ] descs=[]
12-26 20:35:47.049 19031 19048 I FireOSBle:   CHR uuid=00002a24-0000-1000-8000-00805f9b34fb props=[READ] descs=[]
12-26 20:35:47.050 19031 19048 I FireOSBle:   CHR uuid=00002a25-0000-1000-8000-00805f9b34fb props=[READ] descs=[]
12-26 20:35:47.050 19031 19048 I FireOSBle:   CHR uuid=00002a27-0000-1000-8000-00805f9b34fb props=[READ] descs=[]
12-26 20:35:47.050 19031 19048 I FireOSBle:   CHR uuid=00002a26-0000-1000-8000-00805f9b34fb props=[READ] descs=[]
12-26 20:35:47.050 19031 19048 I FireOSBle:   CHR uuid=00002a28-0000-1000-8000-00805f9b34fb props=[READ] descs=[]
12-26 20:35:47.050 19031 19048 I FireOSBle:   CHR uuid=00002a23-0000-1000-8000-00805f9b34fb props=[READ] descs=[]
12-26 20:35:47.050 19031 19048 I FireOSBle:   CHR uuid=00002a2a-0000-1000-8000-00805f9b34fb props=[READ] descs=[]
12-26 20:35:47.050 19031 19048 I FireOSBle:   CHR uuid=00002a50-0000-1000-8000-00805f9b34fb props=[READ] descs=[]
12-26 20:35:47.050 19031 19048 I FireOSBle: SVC[5] uuid=0000d0ff-3c17-d293-8e48-14fe2e4da212 type=0
12-26 20:35:47.050 19031 19048 I FireOSBle:   CHR uuid=0000ffd1-0000-1000-8000-00805f9b34fb props=[WRITE_NO_RESPONSE] descs=[]
12-26 20:35:47.050 19031 19048 I FireOSBle:   CHR uuid=0000ffd2-0000-1000-8000-00805f9b34fb props=[READ] descs=[]
12-26 20:35:47.050 19031 19048 I FireOSBle:   CHR uuid=0000ffd3-0000-1000-8000-00805f9b34fb props=[READ] descs=[]
12-26 20:35:47.051 19031 19048 I FireOSBle:   CHR uuid=0000ffd4-0000-1000-8000-00805f9b34fb props=[READ] descs=[]
12-26 20:35:47.051 19031 19048 I FireOSBle:   CHR uuid=0000fff1-0000-1000-8000-00805f9b34fb props=[READ] descs=[]
12-26 20:35:47.051 19031 19048 I FireOSBle:   CHR uuid=0000ffe0-0000-1000-8000-00805f9b34fb props=[READ] descs=[]
12-26 20:35:47.051 19031 19048 I FireOSBle:   CHR uuid=0000ffe1-0000-1000-8000-00805f9b34fb props=[READ] descs=[]
12-26 20:35:47.051 19031 19048 I FireOSBle:   CHR uuid=0000fff3-0000-1000-8000-00805f9b34fb props=[READ] descs=[]
12-26 20:35:47.051 19031 19048 I FireOSBle:   CHR uuid=0000fff4-0000-1000-8000-00805f9b34fb props=[READ] descs=[]
12-26 20:35:47.051 19031 19048 I FireOSBle:   CHR uuid=0000fff5-0000-1000-8000-00805f9b34fb props=[READ] descs=[]
12-26 20:35:47.051 19031 19048 I FireOSBle: SVC[6] uuid=0000fee7-0000-1000-8000-00805f9b34fb type=0
12-26 20:35:47.051 19031 19048 I FireOSBle:   CHR uuid=0000fea1-0000-1000-8000-00805f9b34fb props=[READ, NOTIFY] descs=[00002902-0000-1000-8000-00805f9b34fb]
12-26 20:35:47.051 19031 19048 I FireOSBle:   CHR uuid=0000fec9-0000-1000-8000-00805f9b34fb props=[READ] descs=[]
12-26 20:35:47.051 19031 19048 I FireOSBle: SVC[7] uuid=0000feea-0000-1000-8000-00805f9b34fb type=0
12-26 20:35:47.052 19031 19048 I FireOSBle:   CHR uuid=0000fee1-0000-1000-8000-00805f9b34fb props=[READ, NOTIFY] descs=[00002902-0000-1000-8000-00805f9b34fb]
12-26 20:35:47.052 19031 19048 I FireOSBle:   CHR uuid=0000fee2-0000-1000-8000-00805f9b34fb props=[WRITE_NO_RESPONSE] descs=[]
12-26 20:35:47.052 19031 19048 I FireOSBle:   CHR uuid=0000fee3-0000-1000-8000-00805f9b34fb props=[NOTIFY] descs=[00002902-0000-1000-8000-00805f9b34fb]
12-26 20:35:47.052 19031 19048 I FireOSBle:   CHR uuid=0000fee5-0000-1000-8000-00805f9b34fb props=[WRITE_NO_RESPONSE] descs=[]
12-26 20:35:47.052 19031 19048 I FireOSBle:   CHR uuid=0000fee6-0000-1000-8000-00805f9b34fb props=[WRITE_NO_RESPONSE] descs=[]
12-26 20:35:47.052 19031 19048 I FireOSBle:   CHR uuid=0000fee4-0000-1000-8000-00805f9b34fb props=[READ] descs=[]
12-26 20:35:47.052 19031 19048 I FireOSBle: SVC[8] uuid=0000180d-0000-1000-8000-00805f9b34fb type=0
12-26 20:35:47.052 19031 19048 I FireOSBle:   CHR uuid=00002a37-0000-1000-8000-00805f9b34fb props=[NOTIFY] descs=[00002902-0000-1000-8000-00805f9b34fb]
12-26 20:35:47.052 19031 19048 I FireOSBle:   CHR uuid=00002a38-0000-1000-8000-00805f9b34fb props=[READ] descs=[]
12-26 20:35:47.052 19031 19048 I FireOSBle:   CHR uuid=00002a39-0000-1000-8000-00805f9b34fb props=[WRITE] descs=[]
12-26 20:35:47.052 19031 19048 I FireOSBle: SVC[9] uuid=000002fd-3c17-d293-8e48-14fe2e4da212 type=0
12-26 20:35:47.053 19031 19048 I FireOSBle:   CHR uuid=0000fd03-0000-1000-8000-00805f9b34fb props=[WRITE_NO_RESPONSE, WRITE] descs=[]
12-26 20:35:47.053 19031 19048 I FireOSBle:   CHR uuid=0000fd04-0000-1000-8000-00805f9b34fb props=[NOTIFY] descs=[00002902-0000-1000-8000-00805f9b34fb]
12-26 20:35:47.076 19031 19048 I FireOSBle: Services discovered=10, queuedReads=4
12-26 20:35:47.196 19031 19048 I FireOSBle: Read uuid=00002a19-0000-1000-8000-00805f9b34fb status=0 bytes=1
12-26 20:35:47.525 19031 19048 I FireOSBle: Read uuid=00002a29-0000-1000-8000-00805f9b34fb status=0 bytes=10
12-26 20:35:47.854 19031 19048 I FireOSBle: Read uuid=00002a28-0000-1000-8000-00805f9b34fb status=0 bytes=14
12-26 20:35:48.184 19031 19048 I FireOSBle: Read uuid=00002a38-0000-1000-8000-00805f9b34fb status=0 bytes=1
```

## 2. Bonus Confirmation: Earlier Same-PID `close()` → `connect()` in `PID 16645`

Observed in the same `logcat` pull from `PID 16645` prior to `PID 19031`:

- `20:33:03.192 16645 16645 D BluetoothGatt: close()` (user tapped `DISCONNECT`)
- `20:33:07.659 16645 16645 D BluetoothGatt: connect() - device: E5:4B:CC:30:84:85, auto: false` (user tapped `CONNECT (READ-ONLY)`)
- `20:33:07.681`–`20:33:09.935`: `onClientConnectionState(status=0)` → `onSearchComplete(Status=0)` → `Services discovered=10, queuedReads=7` → all 7 reads completed with `status=0`.

*(This confirms same-PID disconnect cleanup and reconnect stability in addition to the complete 10-service / 42-characteristic inventory in `PID 19031`.)*
