extends RefCounted

const EDGE := 16
const RADIUS := 4
const SEED := 41027
const TARGETS := [Vector2i(-1, 1), Vector2i(0, 1)]

var raw := 0
var crafted := 0
var milestone := 0
var last_intent := 0
var edits := {}
var player := Vector3(-16.5, 10, 0.5)

func address(position: float) -> Array:
	var block := floori(position)
	return [block, floori(position / EDGE), posmod(block, EDGE)]

func height(x: int, z: int) -> int:
	if absi(x) <= 20 and absi(z) <= 2:
		return 6
	return 6 + floori(2.0 * sin((x + SEED % 47) * 0.12) + 2.0 * cos(z * 0.16))

func tile(cell: Vector3i) -> int:
	if edits.has(cell):
		return edits[cell]
	if cell.x < -128 or cell.x >= 144 or cell.z < -128 or cell.z >= 144 or cell.y < 0:
		return 0
	var top := height(cell.x, cell.z)
	if cell.y > top:
		return 0
	if cell.y == top and Vector2i(cell.x, cell.z) in TARGETS:
		return 2
	return 1

func act(id: int, action: String, cell: Vector3i) -> bool:
	if id <= last_intent:
		return false
	last_intent = id
	match action:
		"mine":
			if tile(cell) != 2:
				return false
			edits[cell] = 0
			raw += 1
		"craft":
			if raw < 2:
				return false
			raw -= 2
			crafted += 1
			milestone = 1
		"place":
			var occupied := AABB(player - Vector3(0.3, 0, 0.3), Vector3(0.6, 1.8, 0.6))
			if crafted == 0 or tile(cell) != 0 or occupied.intersects(AABB(Vector3(cell), Vector3.ONE)):
				return false
			if cell.x < -128 or cell.x >= 144 or cell.z < -128 or cell.z >= 144 or cell.y < 0 or cell.y >= 64:
				return false
			edits[cell] = 3
			crafted -= 1
		_:
			return false
	return true

func inventory() -> Array:
	return [raw, crafted, milestone]

func save_to(path: String) -> Error:
	var file := FileAccess.open(path + ".tmp", FileAccess.WRITE)
	if file == null:
		return FileAccess.get_open_error()
	file.store_var([1, SEED, player, inventory(), last_intent, edits])
	file.flush()
	var result := file.get_error()
	file.close()
	if result != OK:
		return result
	return _commit_save(path)

func _commit_save(path: String) -> Error:
	return DirAccess.rename_absolute(path + ".tmp", path)

func load_from(path: String) -> Error:
	var file := FileAccess.open(path, FileAccess.READ)
	if file == null:
		return FileAccess.get_open_error()
	var data = file.get_var()
	if not data is Array or data.size() != 6 or data[0] != 1 or data[1] != SEED:
		return ERR_FILE_CORRUPT
	if not data[2] is Vector3 or not data[3] is Array or data[3].size() != 3 or not data[4] is int or not data[5] is Dictionary:
		return ERR_FILE_CORRUPT
	player = data[2]
	raw = data[3][0]
	crafted = data[3][1]
	milestone = data[3][2]
	last_intent = data[4]
	edits = data[5]
	return OK
