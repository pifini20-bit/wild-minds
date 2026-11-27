"""A small reader and writer for the game's NBT format (gzipped structure templates)."""
import gzip
import io
import struct

END, BYTE, SHORT, INT, LONG, FLOAT, DOUBLE, BYTE_ARRAY, STRING, LIST, COMPOUND, INT_ARRAY, LONG_ARRAY = range(13)


class Tag:
    """A value with its NBT type (where the type can't be told from the Python value)."""

    def __init__(self, kind, value):
        self.kind = kind
        self.value = value

    def __repr__(self):
        return f"Tag({self.kind}, {self.value!r})"


def _read(f, kind):
    if kind == BYTE:
        return struct.unpack(">b", f.read(1))[0]
    if kind == SHORT:
        return struct.unpack(">h", f.read(2))[0]
    if kind == INT:
        return struct.unpack(">i", f.read(4))[0]
    if kind == LONG:
        return struct.unpack(">q", f.read(8))[0]
    if kind == FLOAT:
        return struct.unpack(">f", f.read(4))[0]
    if kind == DOUBLE:
        return struct.unpack(">d", f.read(8))[0]
    if kind == BYTE_ARRAY:
        n = struct.unpack(">i", f.read(4))[0]
        return list(f.read(n))
    if kind == STRING:
        n = struct.unpack(">H", f.read(2))[0]
        return f.read(n).decode("utf-8")
    if kind == LIST:
        inner = f.read(1)[0]
        n = struct.unpack(">i", f.read(4))[0]
        return [_read(f, inner) for _ in range(n)]
    if kind == COMPOUND:
        out = {}
        while True:
            k = f.read(1)[0]
            if k == END:
                return out
            name = _read(f, STRING)
            out[name] = _read(f, k)
    if kind == INT_ARRAY:
        n = struct.unpack(">i", f.read(4))[0]
        return list(struct.unpack(f">{n}i", f.read(4 * n)))
    if kind == LONG_ARRAY:
        n = struct.unpack(">i", f.read(4))[0]
        return list(struct.unpack(f">{n}q", f.read(8 * n)))
    raise ValueError(kind)


def read(path):
    with gzip.open(path, "rb") as g:
        f = io.BytesIO(g.read())
    kind = f.read(1)[0]
    _read(f, STRING)
    return _read(f, kind)


def _kind(v):
    if isinstance(v, Tag):
        return v.kind
    if isinstance(v, bool):
        return BYTE
    if isinstance(v, int):
        return INT
    if isinstance(v, float):
        return DOUBLE
    if isinstance(v, str):
        return STRING
    if isinstance(v, dict):
        return COMPOUND
    if isinstance(v, list):
        return LIST
    raise TypeError(type(v))


def _write(f, kind, v):
    if isinstance(v, Tag):
        v = v.value
    if kind == BYTE:
        f.write(struct.pack(">b", int(v)))
    elif kind == SHORT:
        f.write(struct.pack(">h", v))
    elif kind == INT:
        f.write(struct.pack(">i", v))
    elif kind == LONG:
        f.write(struct.pack(">q", v))
    elif kind == FLOAT:
        f.write(struct.pack(">f", v))
    elif kind == DOUBLE:
        f.write(struct.pack(">d", v))
    elif kind == STRING:
        b = v.encode("utf-8")
        f.write(struct.pack(">H", len(b)))
        f.write(b)
    elif kind == LIST:
        inner = _kind(v[0]) if v else END
        f.write(bytes([inner]))
        f.write(struct.pack(">i", len(v)))
        for item in v:
            _write(f, inner, item)
    elif kind == COMPOUND:
        for name, item in v.items():
            k = _kind(item)
            f.write(bytes([k]))
            _write(f, STRING, name)
            _write(f, k, item)
        f.write(bytes([END]))
    elif kind == INT_ARRAY:
        f.write(struct.pack(">i", len(v)))
        f.write(struct.pack(f">{len(v)}i", *v))
    elif kind == BYTE_ARRAY:
        f.write(struct.pack(">i", len(v)))
        f.write(bytes(b & 0xFF for b in v))
    elif kind == LONG_ARRAY:
        f.write(struct.pack(">i", len(v)))
        f.write(struct.pack(f">{len(v)}q", *v))
    else:
        raise ValueError(kind)


def write(path, root):
    f = io.BytesIO()
    f.write(bytes([COMPOUND]))
    _write(f, STRING, "")
    _write(f, COMPOUND, root)
    with gzip.open(path, "wb") as g:
        g.write(f.getvalue())
