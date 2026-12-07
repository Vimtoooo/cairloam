"""Exercise the packaged shared host with two independent loopback connections."""
import argparse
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


def connect(stack, port, seat):
    deadline = time.monotonic() + 5
    while True:
        peer = socket.create_connection(("localhost", port), timeout=5)
        peer.sendall(bytes([seat]))
        if receive(peer, 1) == bytes([seat]):
            return stack.enter_context(peer), struct.unpack(">i", receive(peer, 4))[0]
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


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--jdk", type=Path)
    parser.add_argument("--rendered", action="store_true", help="also open two graphical clients and verify terrain pixels")
    args = parser.parse_args()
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
        with socket.create_connection(("localhost", port), timeout=5) as duplicate:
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
                        tests / "SharedSaveInterrupt.java", tests / "SharedDesktopCheck.java"], check=True)
        runtime = os.pathsep.join((folder, cp))
        check_m5_upgrade(stack, command, Path(folder) / "legacy.save")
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
                proc = stack.enter_context(subprocess.Popen([java, "--enable-native-access=ALL-UNNAMED",
                    "-cp", runtime, "SharedDesktopCheck", str(port), folder, str(seat), mode]))
                stack.callback(proc.kill)
                return proc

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
