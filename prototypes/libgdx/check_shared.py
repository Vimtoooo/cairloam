"""Exercise the packaged shared host with two independent loopback connections."""
import argparse
import math
from concurrent.futures import ThreadPoolExecutor
from contextlib import ExitStack
import os
from pathlib import Path
import socket
import struct
import subprocess
import tempfile
from threading import Barrier
import time

PACKAGE = Path(__file__).resolve().parent / "build/desktop"


def loopback(port):
    # Try the default JVM loopback first to avoid a Windows IPv6 retry on every join.
    try:
        return socket.create_connection(("127.0.0.1", port), timeout=5)
    except ConnectionRefusedError:
        return socket.create_connection(("::1", port), timeout=5)


def exchange(peer, action, intent):
    peer.sendall(struct.pack(">Bi", action, intent))
    return struct.unpack(">4i", receive(peer, 16))


def receive(peer, size):
    data = bytearray()
    while len(data) < size:
        chunk = peer.recv(size - len(data))
        if not chunk:
            raise EOFError("Host closed mid-message")
        data.extend(chunk)
    return bytes(data)


def connect(stack, port, seat, characters=False, clock=False, protocol=2):
    deadline = time.monotonic() + 5
    while True:
        peer = loopback(port)
        peer.sendall(bytes([255, protocol, seat | 0x40 | (0x10 if clock else 0) | (0x20 if characters else 0)]))
        if receive(peer, 1) == bytes([seat]):
            cursor, seed, generator = struct.unpack(">iii", receive(peer, 12))
            assert seed == 41027 and generator in (2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20, 21, 22, 23, 24, 25, 26, 27, 28, 29, 30)
            return stack.enter_context(peer), cursor
        peer.close()
        if time.monotonic() >= deadline:
            raise AssertionError(f"Seat {seat} never became available")
        time.sleep(.02)


def start_host(stack, command, *extra):
    host = stack.enter_context(subprocess.Popen([*command, "--host", "0", *extra],
                                                stdout=subprocess.PIPE, text=True))
    stack.callback(host.kill)
    port = int(host.stdout.readline().removeprefix("Hosting on port "))
    return host, port


def check_clock(stack, command, save):
    def sample(peer):
        peer.sendall(edit_request(1))
        receive(peer, 2 * struct.calcsize(">?3d?i") + 9)
        tick, = struct.unpack(">i", receive(peer, 4))
        receive(peer, 73 + 4)  # Belt, slots and empty edit history.
        return tick

    host, port = start_host(stack, command, save)
    a, _ = connect(stack, port, 1, clock=True)
    start = sample(a)
    assert 16200 <= start < 16230
    time.sleep(.35)
    b, _ = connect(stack, port, 2, clock=True)
    joined = sample(b)
    assert joined > start and 0 <= sample(a) - joined < 10
    time.sleep(1)
    end = sample(b)
    assert 45 < end - joined < 90, "Clock must tick once with two seats"
    a.close()
    b.close()
    time.sleep(.5)
    b, _ = connect(stack, port, 2, clock=True)
    resumed = sample(b)
    assert 0 <= resumed - end < 15, "Clock advanced without players"
    host.kill()
    host.wait(timeout=10)
    _, port = start_host(stack, command, save)
    b, _ = connect(stack, port, 2, clock=True)
    assert abs(sample(b) - resumed) < 15, "Clock reset at restart"
    print("Shared clock, late join, empty host and B-first restart passed.")


def check_torch(stack, command, save):
    storage_fixture(save, [bytes([2, 1, 1, 1]), b""], bench=True)
    host, port = start_host(stack, command, save)
    a, _ = connect(stack, port, 1)
    b, _ = connect(stack, port, 2)
    assert craft(a, craft_request(1, 1, [2, 0, 1, 0]), True)[1][0] == (12, 1)
    cell = (-1, 7, 0)
    place = edit_request(1, 2, (-1, 6, 0), cell, material=12)
    placed = edit_frame(a, place)
    assert placed[2][-1] == (*cell, 12) and placed[1] == [(0, 0)] * 36
    assert edit_frame(b, edit_request(2))[2] == placed[2]
    host.kill()
    host.wait(timeout=10)
    _, port = start_host(stack, command, save)
    b, _ = connect(stack, port, 2)
    a, _ = connect(stack, port, 1)
    assert edit_frame(b, edit_request(2))[2] == placed[2] and edit_frame(a, place) == placed
    mine = edit_request(2, 1, cell)
    removed = edit_frame(b, mine)
    assert removed[2][-1] == (*cell, 0) and removed[1][0] == (12, 1)
    assert edit_frame(b, mine) == removed and edit_frame(a, edit_request(1))[2] == removed[2]
    print("Both seats recovered a torch and agreed on one removal.")


def check_strata(stack, command, save):
    shaft = [(-2, y, -1, 0) for y in range(6, -16, -1)]
    with save.open("wb") as out:
        out.write(struct.pack(">iii", 0x434D3505, 41027, 5))
        for x, y, pick in [(-1.5, -15, True), (.5, 7, False)]:
            out.write(struct.pack(">i4d?3iB", 0, x, y, -.5, 0, False, 3, 0, 0, 0))
            out.write(bytes(36) + bytes([pick]))
        out.write(struct.pack(">i", len(shaft)))
        for cell in shaft:
            out.write(struct.pack(">3iB", *cell))
        out.write(bytes(4))
    host, port = start_host(stack, command, save)
    a, _ = connect(stack, port, 1)
    b, _ = connect(stack, port, 2)
    floor = struct.pack(">BiBddib3i", 5, 1, 0, 0, -1.52, 0, -1, -2, -16, -1)
    assert edit_frame(a, floor) == (0, [(0, 0)] * 36, shaft)
    wall = struct.pack(">BiBddib3i", 5, 2, 0, 0, 0, 0, -1, -1, -14, -1)
    shaft.append((-1, -14, -1, 0))
    mined = edit_frame(a, wall)
    assert mined == (0, [(11, 1)] + [(0, 0)] * 35, shaft), mined
    observed = edit_frame(b, edit_request(2))
    assert observed == (0, [(0, 0)] * 36, shaft)
    host.kill()
    host.wait(timeout=10)
    _, port = start_host(stack, command, save)
    b, _ = connect(stack, port, 2)
    a, _ = connect(stack, port, 1)
    assert edit_frame(b, edit_request(2)) == observed and edit_frame(a, wall) == mined
    print("Foundation resisted a pick, both seats saw stone mined, one drop survived restart.")


def check_m5_upgrade(stack, command, save):
    # M5 stored coordinates alone, so its single edit means the west seam is air.
    with save.open("wb") as out:
        out.write(struct.pack(">iii", 0x434D3501, 41027, 2))
        for seat, x in enumerate((-1.5, .5)):
            out.write(struct.pack(">i4d?3iB", 8 if seat == 0 else 0, x, 7, -.5, 0,
                                  False, 3, 0, 0, 0))
            out.write((bytes([2, 1]) if seat == 0 else bytes(2)) + bytes(34))
        out.write(struct.pack(">4i", 1, -1, 6, 1))
    host, port = start_host(stack, command, save)
    a, cursor = connect(stack, port, 1)
    assert cursor == 8 and exchange(a, 0, 0) == (0, 2, 1, 0)
    assert exchange(a, 2, 9) == (0, 0, 2, 0)
    host.kill()
    host.wait(timeout=10)
    _, port = start_host(stack, command, save)
    a, cursor = connect(stack, port, 1)
    assert cursor == 9 and exchange(a, 0, 0) == (0, 0, 2, 0)


def frame_header(action, seat, intent, support=None, belt=-1, since=0):
    # Both miners stand on the level meadow, facing the center of a top face.
    yaw = pitch = 0.
    if support is not None:
        x, y, z = support
        dx = x + .5 - (-1.5 if seat == 1 else .5)
        dz = z + 1.
        yaw = math.atan2(dz, dx)
        pitch = math.atan2(y + .99 - 8.6, math.hypot(dx, dz))
    return struct.pack(">BiBddib", action, intent, 0, yaw, pitch, since, belt)


def edit_request(seat, intent=0, support=None, destination=None, belt=-1, material=1, support_kind=1):
    data = frame_header(6 if destination else 5, seat, intent, support, belt)
    if intent:
        data += struct.pack(">3i", *support)
    if destination:
        data += struct.pack(">3iBB", *destination, support_kind, material)
    return data


def edit_frame(peer, request):
    peer.sendall(request)
    return read_frame(peer)


def check_poses(stack, command):
    _, port = start_host(stack, command)
    a, _ = connect(stack, port, 1)
    b, _ = connect(stack, port, 2, characters=True)

    def pose():
        b.sendall(edit_request(2))
        receive(b, 2 * struct.calcsize(">?3d?i") + 9)
        result = struct.unpack(">ff?i", receive(b, 13))
        receive(b, 73)
        count, = struct.unpack(">i", receive(b, 4))
        receive(b, 13*count)
        return result

    assert pose()[-1] == 0
    request = edit_request(1, 1, (-2,6,0))
    edit_frame(a, request)
    yaw, pitch, _, actions = pose()
    assert abs(yaw-math.pi/2)<.001 and pitch<0 and actions==1
    edit_frame(a, request)
    edit_frame(a, edit_request(1, 2, (-2,6,0)))
    assert pose()[-1] == 1, "Repeated or rejected mine triggered an extra gesture"
    print("Facing and accepted-action snapshots passed.")


def read_frame(peer):
    receive(peer, 2 * struct.calcsize(">?3d?i") + 9)
    belt = receive(peer, 1)[0]
    slots = list(struct.iter_unpack("BB", receive(peer, 72)))
    count, = struct.unpack(">i", receive(peer, 4))
    edits = list(struct.iter_unpack(">3iB", receive(peer, 13 * count))) if count else []
    return belt, slots, edits


def craft_request(seat, intent, grid, station=None, since=0):
    # Same camera and revision header as an edit. The host derives the result from the grid.
    header = frame_header(7, seat, intent, station, since=since)
    target = struct.pack(">?3i", True, *station) if station else bytes([False])
    return header + target + bytes(grid)


def craft(peer, request, accepted):
    peer.sendall(request)
    assert receive(peer, 1) == bytes([accepted])
    return read_frame(peer)


def check_garden_cooking(stack, command, java, runtime, save, meal):
    ingredients, output = {"grain": ([22, 44], 45), "squash": ([54, 43], 55),
                           "pie": ([120, 123, 124], 125)}[meal]
    expected = [(k, 1) for k in ingredients] + [(output, 1)]
    subprocess.run([java, "-cp", runtime, "StageGCheck", str(save), meal], check=True)
    host, port = start_host(stack, command, save)
    a, _ = connect(stack, port, 1)
    b, _ = connect(stack, port, 2)
    fire = (-1, 7, 0)
    grid = ingredients + [0]*(9-len(ingredients))
    request = craft_request(1, 1, grid, fire, since=1)
    made = craft(a, request, True)
    assert made[1][:len(expected)] == expected
    assert craft(a, request, False) == made
    second = craft(b, craft_request(2, 1, grid, fire, since=1), True)
    assert second[1][:len(expected)] == expected
    host.kill()
    host.wait(timeout=10)
    _, port = start_host(stack, command, save)
    b, _ = connect(stack, port, 2)
    a, _ = connect(stack, port, 1)
    assert edit_frame(a, edit_request(1))[1] == made[1]
    assert edit_frame(b, edit_request(2))[1] == second[1]
    print(meal, "cooking, repeated intent and both seats after restart passed.")


def check_craft_limits(stack, command, save):
    # A has no spare slot after paying. B can afford a storage box at the bench.
    bench = (-1, 7, 0)
    with save.open("wb") as out:
        out.write(struct.pack(">iii", 0x434D3502, 41027, 2))
        for x, bag in [(-1.5, bytes([1, 32])*18), (.5, bytes([1, 4, 3, 1])+bytes(32))]:
            out.write(struct.pack(">i4d?3iB", 0, x, 7, -.5, 0, False, 3, 0, 0, 0))
            out.write(bag)
        out.write(struct.pack(">4iB", 1, *bench, 8))
    _, port = start_host(stack, command, save)
    a, _ = connect(stack, port, 1)
    b, _ = connect(stack, port, 2)
    full = edit_frame(a, edit_request(1))
    assert full[1] == [(1, 32)]*18 + [(0,0)]*18
    assert craft(a, craft_request(1, 1, [1]*4), True)[1][18] == (8,1)
    before = edit_frame(b, edit_request(2))
    crate = [1,0,1,0,3,0,0,0,0]
    assert craft(b, craft_request(2, 1, crate, (1, 6, 0)), False) == before
    result = craft(b, craft_request(2, 2, crate, bench), True)
    assert result[1][:2] == [(1, 2), (7, 1)]
    print("Legacy pack expansion and bench-only storage recipe passed.")


BOX = (-1, 7, 0)


def storage_fixture(save, packs, soil=0, *, bench=False):
    with save.open("wb") as out:
        out.write(struct.pack(">iii", 0x434D3503, 41027, 2))
        for x, bag in zip((-1.5, .5), packs, strict=True):
            out.write(struct.pack(">i4d?3iB", 0, x, 7, -.5, 0, False, 3, 0, 0, 0))
            out.write(bag.ljust(36, bytes(1)))
        if bench:
            out.write(struct.pack(">4iBi", 1, -2, 7, -2, 8, 0))
        else:
            out.write(struct.pack(">4iB", 1, *BOX, 7))
            out.write(struct.pack(">14i", 1, *BOX, soil, *([0]*9)))


def box_request(seat, intent=0, slot=-1, count=0, half=False, since=1, aim=BOX):
    data = frame_header(9, seat, intent, aim, since=since) + struct.pack(">3i", *BOX)
    if intent:
        data += struct.pack(">bBi?", slot, 1, count, half)
    return data


def box_frame(peer, *args, **kwargs):
    peer.sendall(box_request(*args, **kwargs))
    stored = struct.unpack(">10i", receive(peer, 40)) if receive(peer, 1)[0] else None
    _, slots, _ = read_frame(peer)
    return (stored[0] if stored else None), slots


def check_held_restart(stack, command, save):
    storage_fixture(save, [bytes([1, 7]), bytes([2, 32])*18])
    host, port = start_host(stack, command, save)
    with loopback(port) as old:
        old.sendall(bytes([255, 1, 65]))
        try:
            assert old.recv(1) == b"", "Old inventory client admitted"
        except ConnectionResetError:
            pass

    def frame(peer, seat, identity=0, seq=0, slot=0, observed=0, held=0, right=False, shortcut=-1):
        data = box_request(seat) + struct.pack(">iq", 0, identity)
        if seq:
            data = data[:1] + struct.pack(">i", seq) + data[5:]
            data += struct.pack(">iHH?b", slot, observed, held, right, shortcut)
        peer.sendall(data)
        assert receive(peer, 1) == bytes([1])
        box_id, page, pages = struct.unpack(">qii", receive(peer, 16))
        assert page == 0 and pages == 1
        chest = struct.unpack(">27H", receive(peer, 54))
        totals = struct.unpack(">10i", receive(peer, 40))
        assert totals[0] == sum(t & 255 for t in chest if t >> 8 == 1)
        receive(peer, 2 * struct.calcsize(">?3d?i") + 11)
        bag = struct.unpack(">36H", receive(peer, 72))
        pointer, source, locks, edits = struct.unpack(">Hi18xQi", receive(peer, 36))
        assert locks == expected_locks[seat]
        assert edits == 0
        assert receive(peer, 8) == bytes(8), 'Unexpected hit'
        assert receive(peer, 1) == bytes([0]), 'Unexpected world rules section'
        return box_id, chest[0], bag, pointer

    expected_locks = {1: 0, 2: 0}
    a, _ = connect(stack, port, 1, protocol=46)
    cid, _, bag, _ = frame(a, 1)
    assert bag[0] == 263
    assert frame(a, 1, cid, 1, 0, 263)[3] == 263
    for n in range(3):
        _, stored, bag, pointer = frame(a, 1, cid, n+2, 36, 256+n if n else 0, 263-n, True)
        assert stored == 257+n and pointer == 262-n and not any(bag)
    a.shutdown(socket.SHUT_WR)
    a, seq = connect(stack, port, 1, protocol=46)
    assert seq == 4
    expected = (cid, 259, (260,)+(0,)*35, 0)
    assert frame(a, 1, cid, 4, 36, 259) == expected
    expected_locks[2] = 1 << 35
    other, _ = connect(stack, port, 2, protocol=46)
    frame(other, 2, cid, 1, 35, shortcut=-3)
    frame(other, 2, cid, 1, 35, shortcut=-3)
    host.kill()
    host.wait(timeout=10)
    _, port = start_host(stack, command, save)
    b, _ = connect(stack, port, 2, protocol=46)
    a, _ = connect(stack, port, 1, protocol=46)
    assert frame(b, 2) == (cid, 259, (544,)*18+(0,)*18, 0)
    assert frame(a, 1) == expected
    print("Held seven, stored three, recovered four through disconnect, retry and B-first restart.")

    def stage(peer, seq, slot, observed, held, right=False):
        payload = struct.pack(">BiHH?b", 255, slot, observed, held, right, -1)
        peer.sendall(frame_header(8, 1, seq, since=1) + payload)
        receive(peer, 2 * struct.calcsize(">?3d?i") + 11)
        slots = struct.unpack(">36H", receive(peer, 72))
        cursor, source, *cells, edits = struct.unpack(">Hi9H8xi", receive(peer, 36))
        assert edits == 0
        assert receive(peer, 8) == bytes(8), 'Unexpected hit'
        assert receive(peer, 1) == bytes([0]), 'Unexpected world rules section'
        return slots, cursor, cells

    stage(a, 5, 0, 260, 0)
    slots, cursor, cells = stage(a, 6, 64, 0, 260)
    assert not any(slots) and cursor == 0 and cells == [260] + [0]*8
    slots, cursor, cells = stage(a, 7, 64, 260, 0, True)
    assert cursor == 258 and cells == [258] + [0]*8
    a.shutdown(socket.SHUT_WR)
    a, seq = connect(stack, port, 1, protocol=46)
    assert seq == 7 and frame(a, 1) == expected
    assert frame(b, 2) == (cid, 259, (544,)*18+(0,)*18, 0)
    print("Disconnect with two items on the pointer and two in the grid recovered four once.")


def check_storage(stack, command, crash_command, folder):
    save = Path(folder) / "box.save"
    storage_fixture(save, [bytes([1, 7]), b""])
    crash, port = start_host(stack, crash_command, save)
    a, _ = connect(stack, port, 1)
    a.sendall(box_request(1, 1, 0, 7, True))
    assert crash.wait(timeout=10) == 73
    staged = save.with_suffix(".save.tmp").read_bytes()
    assert struct.unpack_from(">i", staged, 12)[0] == 1 and struct.unpack_from(">i", staged, -48-24-20)[0] == 4  # One chest with two runs.
    host, port = start_host(stack, command, save)
    a, cursor = connect(stack, port, 1)
    before = box_frame(a, 1)
    assert cursor == 0 and before[0] == 0 and before[1][0] == (1, 7)
    assert box_frame(a, 1, 1, 0, 7, aim=(-3, 6, -1)) == (None, before[1])
    b, _ = connect(stack, port, 2)
    a.sendall(box_request(1, 2, 0, 7, True))
    deadline = time.monotonic() + 5
    while box_frame(b, 2)[0] != 4:
        assert time.monotonic() < deadline
    a.close()
    a, cursor = connect(stack, port, 1)
    after = box_frame(a, 1, 2, 0, 3)
    assert cursor == 2 and after[0] == 4 and after[1][0] == (1, 3)
    assert edit_frame(b, edit_request(2, 1, BOX))[2] == [(*BOX, 7)]
    host.kill()
    host.wait(timeout=10)
    _, port = start_host(stack, command, save)
    b, _ = connect(stack, port, 2)
    a, cursor = connect(stack, port, 1)
    assert cursor == 2 and box_frame(a, 1, 2, 0, 3) == after
    assert box_frame(b, 2)[0] == 4
    ready = Barrier(2)
    def take(seat):
        ready.wait(timeout=5)
        return box_frame((a,b)[seat-1], seat, 3, count=4)
    with ThreadPoolExecutor(2) as workers:
        results = list(workers.map(take, (1,2)))
    assert [r[0] for r in results] == [0, 0]
    assert [r[1][0][1] for r in results] in ([7, 0], [3, 4])
    broken = edit_frame(a, edit_request(1, 4, BOX))
    assert broken[1][1] == (7, 1) and broken[2][-1] == (*BOX, 0)
    replaced = edit_frame(a, edit_request(1, 5, (-1, 6, 0), BOX, belt=1, material=7))
    assert replaced[2][-1] == (*BOX, 7)
    amount = replaced[1][0][1]
    assert box_frame(a, 1, 6, 0, amount) == (None, replaced[1])
    assert box_frame(a, 1, 7, 0, amount, since=3)[0] == amount
    # The observed count is a precondition. A stale withdrawal must not take newer deposits.
    assert box_frame(a, 1, 8, count=amount-1, since=3)[0] == amount
    remaining, slots = box_frame(a, 1, 9, count=amount, half=True, since=3)
    assert remaining == amount//2 and slots[0] == (1, amount-remaining)

    limits = Path(folder) / "capacity.save"
    storage_fixture(limits, [bytes([1,32])*18, bytes([1,31])+bytes([1,32])*17], 5)
    _, port = start_host(stack, command, limits)
    a, _ = connect(stack, port, 1)
    b, _ = connect(stack, port, 2)
    assert box_frame(a, 1, 1, count=5) == (0, [(1,32)]*18+[(1,5)]+[(0,0)]*17)
    assert box_frame(b, 2, 1, count=5) == (0, [(1,31)]+[(1,32)]*17+[(0,0)]*18)
    print("Shared box race, capacity, stale targets, lost response and interrupted transfer passed.")


def check_crafting(stack, command, save, fixture):
    subprocess.run([*fixture, save, "41027", "0"], check=True)
    host, port = start_host(stack, command, save)
    a, _ = connect(stack, port, 1)
    b, _ = connect(stack, port, 2)
    before = edit_frame(a, edit_request(1))
    assert before[1][0] == (17, 8)
    assert craft(a, craft_request(1, 9, [17, 17, 17, 0]), False) == before
    assert craft(a, craft_request(1, 10, [1]*4), False) == before
    request = craft_request(1, 11, [17]*4)
    a.sendall(request)
    a.shutdown(socket.SHUT_WR)
    a, cursor = connect(stack, port, 1)
    assert cursor == 11
    recovered = craft(a, request, False)
    assert recovered[1][:2] == [(17, 4), (8, 1)]
    swap = frame_header(8, 1, 12) + bytes([1])
    assert edit_frame(a, swap)[1][:2] == [(8, 1), (17, 4)]
    assert edit_frame(a, swap)[1][:2] == [(8, 1), (17, 4)]
    bench = (-1, 7, 0)
    # A bench is usable by the other miner. Reject an unrelated station first.
    for intent, x in enumerate((0, -1), 1):
        amber = edit_frame(b, edit_request(2, intent, (x, 6, 1)))
    assert amber[1][0] == (2, 2)
    placed = edit_frame(a, edit_request(1, 13, (-1, 6, 0), bench, material=8))
    assert placed[2][-1] == (*bench, 8)
    amber = edit_frame(b, edit_request(2))
    masonry = [0]*7 + [2, 2]
    assert craft(b, craft_request(2, 3, masonry, (1, 6, 0)), False) == amber
    made = craft(b, craft_request(2, 4, masonry, bench), True)
    assert made[1][0] == (3, 1)
    assert edit_frame(a, edit_request(1)) == placed
    host.kill()
    host.wait(timeout=10)
    _, port = start_host(stack, command, save)
    b, cursor = connect(stack, port, 2)
    assert cursor == 4 and edit_frame(b, edit_request(2)) == made
    a, cursor = connect(stack, port, 1)
    assert cursor == 13 and craft(a, request, False) == placed
    edit_frame(b, edit_request(2, 5, bench))
    stale = craft(a, craft_request(1, 14, [17,17,0,17,17,0,0,0,0], bench), False)
    assert stale[1] == placed[1] and stale[2][-1] == (*bench, 0)
    assert craft(a, craft_request(1, 15, [17]*4), True)[1][0] == (8, 1)
    sticks = save.with_name("sticks.save")
    subprocess.run([*fixture, sticks, "41027", "0"], check=True)
    _, port = start_host(stack, command, sticks)
    player, _ = connect(stack, port, 1)
    horizontal = craft(player, craft_request(1, 1, [17,17,0,0]), False)
    assert horizontal[1][0] == (17, 4)
    vertical = craft(player, craft_request(1, 2, [17,0,17,0]), True)
    assert (17, 2) in vertical[1] and (84, 4) in vertical[1]
    print("Personal crafting, stick orientation, bench access, stale bench, lost reply, swap and restart passed.")


def check_placement(stack, command, save):
    host, port = start_host(stack, command, save)
    peers = [connect(stack, port, seat)[0] for seat in (1, 2)]
    for seat, peer in enumerate(peers, 1):
        for intent, z in enumerate((0, 1, 2), 1):
            x = -2 if seat == 1 else 1
            _, slots, _ = edit_frame(peer, edit_request(seat, intent, (x, 6, z)))
            assert slots[0] == (1, intent)
    a, b = peers
    support, target = (-1, 6, 0), (-1, 7, 0)
    def place(seat, intent, hit=support, cell=target, **kw):
        return edit_request(seat, intent, hit, cell, **kw)

    # Both bodies, incorrect destination, changed support material and empty belt.
    for intent, request in enumerate((
            place(1, 4, (-2, 6, -1), (-2, 7, -1)),
            place(1, 5, (0, 6, -1), (0, 7, -1)),
            place(1, 6, cell=(-1, 8, 0)), place(1, 7, support_kind=2),
            place(1, 8, belt=8)), 4):
        _, slots, edits = edit_frame(a, request)
        assert slots[0] == (1, 3) and len(edits) == 6, f"Invalid place accepted at intent {intent}"

    ready = Barrier(2)
    def race(seat):
        ready.wait(timeout=5)
        return edit_frame(peers[seat-1], place(seat, 10, belt=0))
    with ThreadPoolExecutor(2) as workers:
        results = list(workers.map(race, (1, 2)))
    assert sorted(result[1][0][1] for result in results) == [2, 3]
    assert results[0][2] == results[1][2] and results[0][2][6:] == [(*target, 1)]

    # A places again; B observes the commit before A closes without reading its reply.
    second, third = (-2, 7, -2), (-1, 7, -1)
    a.sendall(place(1, 11, (-2, 6, -2), second))
    deadline = time.monotonic() + 5
    while True:
        _, _, edits = edit_frame(b, edit_request(2))
        if edits[-1] == (*second, 1):
            break
        assert time.monotonic() < deadline
    a.close()
    a, cursor = connect(stack, port, 1)
    assert cursor == 11
    _, slots, edits = edit_frame(a, place(1, 11, (-1, 6, -1), third))
    assert len(edits) == 8 and slots[0][1] == results[0][1][0][1] - 1
    # Mine the placed block, then rebuild it. The history must retain each transition.
    _, _, edits = edit_frame(b, edit_request(2, 12, target))
    assert edits[-1] == (*target, 0)
    rebuilt = edit_frame(b, place(2, 13))
    assert rebuilt[2][-1] == (*target, 1)
    _, slots, _ = edit_frame(b, edit_request(2, 14, (0, 6, 1)))
    assert slots[1] == (2, 1)
    expected_b = edit_frame(b, place(2, 15, (1, 6, -1), (1, 7, -1), belt=1, material=2))
    assert expected_b[0] == 1 and expected_b[1][1] == (0, 0) and expected_b[1][0] == rebuilt[1][0]
    expected_a = edit_frame(a, edit_request(1))
    assert expected_b[2][-1] == (1, 7, -1, 2) and expected_a[2] == expected_b[2]
    host.kill()
    host.wait(timeout=10)
    _, port = start_host(stack, command, save)
    b, cursor = connect(stack, port, 2)
    assert cursor == 15 and edit_frame(b, edit_request(2)) == expected_b
    a, cursor = connect(stack, port, 1)
    assert cursor == 11 and edit_frame(a, place(1, 11, (-1, 6, -1), third)) == expected_a
    # Prove that the retry target was reachable and the remaining soil was usable.
    _, slots, edits = edit_frame(a, place(1, 12, (-1, 6, -1), third))
    assert edits == [*expected_a[2], (*third, 1)] and slots[0][1] == expected_a[1][0][1] - 1
    print("Placement contention, body and face rejection, unread reply and B-first restart passed.")


def desktop_jdk(jdk):
    # Oracle's Windows javapath launcher spawns a separate JVM. Killing the
    # launcher leaves the host holding the world lock during restart checks.
    if jdk is not None or os.name != "nt":
        return jdk
    probe = subprocess.run(["java", "-XshowSettings:properties", "-version"],
                           capture_output=True, text=True, errors="replace", check=True)
    for line in probe.stderr.splitlines():
        key, _, value = line.partition("=")
        if key.strip() == "java.home":
            home = Path(value.strip())
            if (home / "bin/java.exe").is_file() and (home / "bin/javac.exe").is_file():
                return home
    return None


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--jdk", type=Path)
    parser.add_argument("--rendered", action="store_true", help="also open two graphical clients and verify terrain pixels")
    args = parser.parse_args()
    args.jdk = desktop_jdk(args.jdk)
    java = args.jdk / "bin/java" if args.jdk else "java"
    cp = os.pathsep.join(map(str, (PACKAGE / "first-trip-1.0.jar", PACKAGE / "dependency/*")))
    command = [java, "-cp", cp, "TripDesktop"]
    with ExitStack() as stack:
        host, port = start_host(stack, command)
        peers = [connect(stack, port, seat)[0] for seat in (1, 2)]
        for peer in peers:
            assert exchange(peer, 0, 0) == (2, 2, 0, 0)
        ready = Barrier(2)
        def race(peer):
            ready.wait(timeout=5)
            return exchange(peer, 1, 1)
        with ThreadPoolExecutor(2) as workers:
            first, second = workers.map(race, peers)
        assert first == second and first[:2] == (0, 2) and sorted(first[2:]) == [0, 1], (first, second)
        loser = first[2:].index(0)
        assert exchange(peers[loser], 2, 1) == first, "Reused intent mined the other block"
        assert exchange(peers[loser], 2, 2) == (0, 0, 1, 1)
        assert exchange(peers[1-loser], 0, 0) == (0, 0, 1, 1)
        for peer in peers:
            peer.close()
        assert host.poll() is None

    with ExitStack() as stack:
        _, port = start_host(stack, command)
        a, _ = connect(stack, port, 1)
        b, _ = connect(stack, port, 2)
        with loopback(port) as duplicate:
            duplicate.sendall(bytes([1]))
            assert receive(duplicate, 1) == bytes([0])
        a.sendall(struct.pack(">Bi", 1, 7))
        # Observe the commit from B before dropping A's unread reply.
        deadline = time.monotonic() + 5
        while exchange(b, 0, 0) != (0, 2, 1, 0):
            assert time.monotonic() < deadline
        a.close()
        a, cursor = connect(stack, port, 1)
        assert cursor == 7
        assert exchange(a, 1, 7) == exchange(b, 0, 0) == (0, 2, 1, 0)
        assert exchange(a, 2, 7) == (0, 2, 1, 0), "Retry reached an intact target"
        a.close()
        assert exchange(b, 2, 1) == (0, 0, 1, 1)
        a, cursor = connect(stack, port, 1)
        assert exchange(a, 0, 0) == (0, 0, 1, 1) and cursor == 7

    # Use the same interactive client entry point that players launch.
    with ExitStack() as stack:
        host, port = start_host(stack, command)
        for player, inputs, expected in [
                (1, "west\nquit\n", "West Air | East Amber | Amber P1 1 P2 0"),
                (2, "west\neast\nquit\n", "West Air | East Air | Amber P1 1 P2 1")]:
            run = subprocess.run([*command, "--join", str(port), "AB"[player-1]], input=inputs, text=True,
                                 capture_output=True, check=True, timeout=10)
            assert f"Player {player}." in run.stdout and expected in run.stdout, run.stdout
        assert host.poll() is None
    print("Two-client contention, per-player retries, shared state and packaged console clients passed.")

    with tempfile.TemporaryDirectory() as folder, ExitStack() as stack:
        javac = args.jdk / "bin/javac" if args.jdk else "javac"
        tests = Path(__file__).resolve().parents[2] / "tests"
        subprocess.run([javac, "--release", "21", "-cp", cp, "-d", folder,
                        tests / "EfficiencyCheck.java", tests / "MiningCheck.java", tests / "ControlsCheck.java", tests / "FrontierCheck.java", tests / "SettlementCheck.java", tests / "StageGCheck.java", tests / "TrailCheck.java", tests / "PlanningCheck.java", tests / "StageFCheck.java", tests / "WaterCheck.java", tests / "VarietyCheck.java", tests / "HabitatCheck.java", tests / "DeepCheck.java", tests / "UnderCheck.java", tests / "BiomeCheck.java", tests / "RegionalCheck.java", tests / "WeatherCheck.java", tests / "WildernessCheck.java", tests / "CorrectionsCheck.java", tests / "BuilderCheck.java", tests / "DynamicCheck.java", tests / "SkiffCheck.java", tests / "RiverCheck.java", tests / "StageCCheck.java", tests / "StageECheck.java", tests / "StageBCheck.java", tests / "PickCheck.java", tests / "FoodCheck.java", tests / "MaterialAudioCheck.java", tests / "SupplyPreview.java", tests / "SharedSaveInterrupt.java", tests / "SharedDesktopCheck.java",
                        tests / "SharedExplorationCheck.java", tests / "AgricultureCheck.java"], check=True)
        runtime = os.pathsep.join((folder, cp))
        subprocess.run([java, "-cp", runtime, "EfficiencyCheck"], check=True)
        subprocess.run([java, "-cp", runtime, "MiningCheck"], check=True)
        subprocess.run([java, "-cp", runtime, "ControlsCheck"], check=True)
        subprocess.run([java, "-cp", runtime, "FrontierCheck"], check=True)
        subprocess.run([java, "-cp", runtime, "SettlementCheck"], check=True)
        subprocess.run([java, "-cp", runtime, "StageGCheck"], check=True)
        subprocess.run([java, "-cp", runtime, "AgricultureCheck"], check=True)
        subprocess.run([java, "-cp", runtime, "TrailCheck"], check=True)
        subprocess.run([java, "-cp", runtime, "PlanningCheck"], check=True)
        subprocess.run([java, "-cp", runtime, "StageFCheck", folder], check=True)
        subprocess.run([java, "-cp", runtime, "StageECheck"], check=True)
        subprocess.run([java, "-cp", runtime, "StageCCheck"], check=True)
        subprocess.run([java, "-cp", runtime, "VarietyCheck"], check=True)
        subprocess.run([java, "-cp", runtime, "HabitatCheck"], check=True)
        subprocess.run([java, "-cp", runtime, "DeepCheck"], check=True)
        subprocess.run([java, "-cp", runtime, "BiomeCheck"], check=True)
        subprocess.run([java, "-cp", runtime, "RegionalCheck"], check=True)
        subprocess.run([java, "-cp", runtime, "WeatherCheck"], check=True)
        subprocess.run([java, "-cp", runtime, "WildernessCheck"], check=True)
        subprocess.run([java, "-cp", runtime, "CorrectionsCheck"], check=True)
        subprocess.run([java, "-cp", runtime, "BuilderCheck"], check=True)
        subprocess.run([java, "-cp", runtime, "DynamicCheck"], check=True)
        subprocess.run([java, "-cp", runtime, "UnderCheck"], check=True)
        subprocess.run([java, "-cp", runtime, "SkiffCheck"], check=True)
        subprocess.run([java, "-cp", runtime, "RiverCheck"], check=True)
        subprocess.run([java, "-cp", runtime, "WaterCheck"], check=True)
        subprocess.run([java, "-cp", runtime, "StageBCheck"], check=True)
        subprocess.run([java, "-cp", runtime, "PickCheck"], check=True)
        subprocess.run([java, "-cp", runtime, "FoodCheck", folder], check=True)
        subprocess.run([java, "-cp", runtime, "MaterialAudioCheck"], check=True)
        subprocess.run([java, "-cp", runtime, "SharedExplorationCheck"], check=True)
        for meal in ("squash", "grain", "pie"):
            check_garden_cooking(stack, command, java, runtime, Path(folder) / f"{meal}.save", meal)
        check_poses(stack, command)
        check_clock(stack, command, Path(folder) / "clock.save")
        check_torch(stack, command, Path(folder) / "torch.save")
        check_strata(stack, command, Path(folder) / "shaft.save")
        check_m5_upgrade(stack, command, Path(folder) / "legacy.save")
        check_placement(stack, command, Path(folder) / "placement.save")
        check_crafting(stack, command, Path(folder) / "crafting.save", [java, "-cp", runtime, "ControlsCheck"])
        check_craft_limits(stack, command, Path(folder) / "limits.save")
        check_held_restart(stack, command, Path(folder) / "held.save")
        check_storage(stack, command, [java, "-cp", runtime, "SharedSaveInterrupt"], folder)
        save = Path(folder) / "interrupted.save"
        crash, port = start_host(stack, [java, "-cp", runtime, "SharedSaveInterrupt"], save)
        a, _ = connect(stack, port, 1)
        a.sendall(struct.pack(">Bi", 1, 1))
        assert crash.wait(timeout=10) == 73
        assert save.with_suffix(".save.tmp").is_file()
        host, port = start_host(stack, command, save)
        a, cursor = connect(stack, port, 1)
        assert cursor == 0 and exchange(a, 0, 0) == (2, 2, 0, 0)
        assert exchange(a, 1, 1) == (0, 2, 1, 0)
        host.kill()
        host.wait(timeout=10)
        _, port = start_host(stack, command, save)
        b, _ = connect(stack, port, 2)
        a, cursor = connect(stack, port, 1)
        assert cursor == 1 and exchange(a, 2, 1) == exchange(b, 0, 0) == (0, 2, 1, 0)
        print("Both sides of atomic publication recovered consistent terrain, packs and intent cursors.")

        if args.rendered:
            def wait_for(signal):
                deadline = time.monotonic() + 40
                while not (Path(folder) / signal).exists():
                    if time.monotonic() >= deadline:
                        raise RuntimeError(f"Missing graphical observation: {signal}")
                    time.sleep(.05)

            def client(seat, mode):
                # Concurrent Windows clients must not extract native libraries into the same file.
                scratch = Path(folder) / f"native-{seat}"
                scratch.mkdir(exist_ok=True)
                proc = stack.enter_context(subprocess.Popen([java, f"-Djava.io.tmpdir={scratch}",
                    "--enable-native-access=ALL-UNNAMED",
                    "-cp", runtime, "SharedDesktopCheck", str(port), folder, str(seat), mode]))
                stack.callback(proc.kill)
                return proc

            midnight = Path(folder) / "midnight.save"
            with midnight.open("wb") as out:
                out.write(struct.pack(">iii", 0x434D3507, 41027, 5))
                for x, bag in [(-1.5, bytes([12, 1])), (.5, b"")]:
                    out.write(struct.pack(">i4d?3iB", 0, x, 7, -.5, 0, False, 3, 0, 0, 0))
                    out.write(bag.ljust(36, bytes(1)) + bytes(1))
                out.write(bytes(12))  # Midnight, no edits or boxes.
            _, port = start_host(stack, command, midnight)
            a, b = client(1, "lighting"), client(2, "lighting")
            assert a.wait(timeout=75)==0 and b.wait(timeout=75)==0
            print("Both midnight views brightened and returned to their original pixels.")

            _, port = start_host(stack, command, Path(folder) / "miners.save")
            viewer, actor = client(1, "characters"), client(2, "characters")
            assert actor.wait(timeout=75)==0 and viewer.wait(timeout=75)==0
            print("Player label, facing, crouch, stride, jump, mining swing and departure passed.")

            expedition = Path(folder) / "expedition.save"
            subprocess.run([java, "-cp", runtime, "ControlsCheck", expedition, "-3", "1"], check=True)
            host, port = start_host(stack, command, expedition, "-3")
            scout, builder = client(1, "outward"), client(2, "outward")
            assert scout.wait(timeout=75) == 0
            assert builder.wait(timeout=75) == 0
            host.kill()
            host.wait(timeout=10)
            _, port = start_host(stack, command, expedition)
            builder = client(2, "return")
            wait_for("camp-resumed")
            assert client(1, "return").wait(timeout=75) == 0
            assert builder.wait(timeout=75) == 0
            print("Seeded expedition, independent streaming, pick, B-first restart and camp marker passed.")

            shared_box = Path(folder) / "graphical-box.save"
            storage_fixture(shared_box, [bytes([1, 9, 3, 1]), b""], bench=True)
            _, port = start_host(stack, command, shared_box)
            builder, visitor = client(1, "storage"), client(2, "storage")
            assert builder.wait(timeout=60) == 0
            assert visitor.wait(timeout=60) == 0
            print("Two windows crafted, placed, shared, emptied and recovered a storage box.")

            subprocess.run([java, "-cp", runtime, "ControlsCheck", Path(folder) / "workshop.save", "41027", "0"], check=True)
            _, port = start_host(stack, command, Path(folder) / "workshop.save")
            builder, artisan = client(1, "craft"), client(2, "craft")
            assert builder.wait(timeout=60) == 0
            assert artisan.wait(timeout=60) == 0
            print("Two windows crafted a field bench and masonry and closed a removed bench.")

            _, port = start_host(stack, command, Path(folder) / "camp.save")
            builder, observer = client(1, "build"), client(2, "build")
            assert observer.wait(timeout=60) == 0
            assert client(2, "visit").wait(timeout=60) == 0
            assert builder.wait(timeout=60) == 0
            print("Two windows rendered a right-click soil placement and the returning observer recovered it.")

            meadow = Path(folder) / "graphical.save"
            host, port = start_host(stack, command, meadow)
            a, b = client(1, "play"), client(2, "play")
            assert a.wait(timeout=60) == 0
            wait_for("away")
            assert client(1, "live").wait(timeout=60) == 0
            assert b.wait(timeout=60) == 0
            host.kill()
            host.wait(timeout=10)
            _, port = start_host(stack, command, meadow)
            b = client(2, "restart")
            wait_for("restart2")
            a = client(1, "restart")
            assert a.wait(timeout=60) == b.wait(timeout=60) == 0
            print("Rendered race, live rejoin and reverse-order restart restored both miners and all four edits.")


if __name__ == "__main__":
    main()
