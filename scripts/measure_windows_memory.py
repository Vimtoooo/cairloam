"""Write the direct child's lifetime peak working set in bytes after a successful exit."""
import ctypes
from ctypes import wintypes
import json
from pathlib import Path
import subprocess
import sys


class MemoryCounters(ctypes.Structure):
    # Layout of the Windows PROCESS_MEMORY_COUNTERS structure.
    _fields_ = [
        ("cb", wintypes.DWORD), ("page_faults", wintypes.DWORD),
        ("peak_working_set", ctypes.c_size_t), ("working_set", ctypes.c_size_t),
        ("peak_paged_pool", ctypes.c_size_t), ("paged_pool", ctypes.c_size_t),
        ("peak_nonpaged_pool", ctypes.c_size_t), ("nonpaged_pool", ctypes.c_size_t),
        ("pagefile_usage", ctypes.c_size_t), ("peak_pagefile_usage", ctypes.c_size_t),
    ]


def main():
    output, *command = sys.argv[1:]
    kernel = ctypes.WinDLL("kernel32", use_last_error=True)
    kernel.OpenProcess.argtypes = [wintypes.DWORD, wintypes.BOOL, wintypes.DWORD]
    kernel.OpenProcess.restype = wintypes.HANDLE
    kernel.CloseHandle.argtypes = [wintypes.HANDLE]
    get_memory = kernel.K32GetProcessMemoryInfo
    get_memory.argtypes = [wintypes.HANDLE, ctypes.POINTER(MemoryCounters), wintypes.DWORD]
    with subprocess.Popen(command) as child:
        handle = kernel.OpenProcess(0x0410, False, child.pid)  # QUERY_INFORMATION | VM_READ
        try:
            if not handle:
                raise ctypes.WinError(ctypes.get_last_error())
            status = child.wait(timeout=160)
            if status:
                sys.exit(status)
            counters = MemoryCounters()
            counters.cb = ctypes.sizeof(counters)
            if not get_memory(handle, ctypes.byref(counters), counters.cb):
                raise ctypes.WinError(ctypes.get_last_error())
            if not counters.peak_working_set:
                raise ValueError("Windows returned an empty peak working set")
        finally:
            if child.poll() is None:
                child.kill()
            if handle:
                kernel.CloseHandle(handle)
    Path(output).write_text(json.dumps({"peak_working_set_bytes": counters.peak_working_set}),
                            encoding="utf-8")


if __name__ == "__main__":
    main()
