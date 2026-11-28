extends Node3D

const World := preload("res://world.gd")
const Terrain := preload("res://terrain.gd")
var save_path := "user://first-trip.save"
var world := World.new()
var terrain := Terrain.new()
var body := CharacterBody3D.new()
var eye := Camera3D.new()
var hud := Label.new()
var chunk := Vector2i.MAX
var can_save := true

func _ready() -> void:
	if FileAccess.file_exists(save_path) and world.load_from(save_path) != OK:
		can_save = false
	get_tree().auto_accept_quit = false
	terrain.world = world
	add_child(terrain)
	add_child(body)
	var collider := CollisionShape3D.new()
	var box := BoxShape3D.new()
	box.size = Vector3(0.6, 1.8, 0.6)
	collider.shape = box
	collider.position.y = 0.9
	body.add_child(collider)
	body.position = world.player
	body.add_child(eye)
	eye.position.y = 1.6
	eye.rotation.y = -PI / 2
	var sun := DirectionalLight3D.new()
	add_child(sun)
	sun.rotation_degrees = Vector3(-60, -30, 0)
	var sky := WorldEnvironment.new()
	sky.environment = Environment.new()
	sky.environment.background_mode = Environment.BG_CLEAR_COLOR
	sky.environment.ambient_light_source = Environment.AMBIENT_SOURCE_COLOR
	sky.environment.ambient_light_color = Color.WHITE
	sky.environment.ambient_light_energy = 0.55
	add_child(sky)
	var layer := CanvasLayer.new()
	add_child(layer)
	layer.add_child(hud)
	hud.position = Vector2(12, 10)
	var cross := Label.new()
	layer.add_child(cross)
	cross.text = "+"
	cross.set_anchors_and_offsets_preset(Control.PRESET_CENTER)
	update_hud()
	stream()
	Input.mouse_mode = Input.MOUSE_MODE_CAPTURED

func stream() -> void:
	var current := Vector2i(floori(body.position.x / World.EDGE), floori(body.position.z / World.EDGE))
	if current != chunk:
		chunk = current
		terrain.stream(body.position)

func _physics_process(delta: float) -> void:
	var input := Vector3(float(Input.is_key_pressed(KEY_D)) - float(Input.is_key_pressed(KEY_A)), 0, float(Input.is_key_pressed(KEY_S)) - float(Input.is_key_pressed(KEY_W)))
	move_player(input, Input.is_key_pressed(KEY_SPACE), delta)

func move_player(input: Vector3, jump: bool, delta: float, timed := false) -> int:
	var started := Time.get_ticks_usec() if timed else 0
	var walk := input.normalized().rotated(Vector3.UP, eye.rotation.y) * 5
	body.velocity.x = walk.x
	body.velocity.z = walk.z
	body.velocity.y -= 18 * delta
	if body.is_on_floor() and jump:
		body.velocity.y = 7
	body.move_and_slide()
	if body.position.y < -4:
		body.position = Vector3(-16.5, 10, 0.5)
		body.velocity = Vector3.ZERO
	world.player = body.position
	var elapsed := Time.get_ticks_usec() - started if timed else 0
	stream()
	return elapsed

func _unhandled_input(event: InputEvent) -> void:
	if event is InputEventKey and event.pressed and not event.echo:
		if event.keycode == KEY_ESCAPE:
			Input.mouse_mode = Input.MOUSE_MODE_VISIBLE
		if event.keycode == KEY_C:
			world.act(world.last_intent + 1, "craft", Vector3i.ZERO)
			update_hud()
		if event.keycode == KEY_F5:
			persist()
	if event is InputEventMouseMotion and Input.mouse_mode == Input.MOUSE_MODE_CAPTURED:
		eye.rotation.y -= event.relative.x * 0.002
		eye.rotation.x = clampf(eye.rotation.x - event.relative.y * 0.002, -1.52, 1.52)
	if event is InputEventMouseButton and event.pressed:
		if Input.mouse_mode != Input.MOUSE_MODE_CAPTURED:
			Input.mouse_mode = Input.MOUSE_MODE_CAPTURED
			return
		if event.button_index in [MOUSE_BUTTON_LEFT, MOUSE_BUTTON_RIGHT]:
			edit(event.button_index == MOUSE_BUTTON_RIGHT)

func edit(place: bool, timed := false) -> int:
	var accepted := 0
	var start := eye.global_position
	var ray := PhysicsRayQueryParameters3D.create(start, start - eye.global_basis.z * 5)
	ray.exclude = [body.get_rid()]
	var hit := get_world_3d().direct_space_state.intersect_ray(ray)
	if hit.is_empty():
		return 0
	var point: Vector3 = hit.position + hit.normal * (0.01 if place else -0.01)
	var cell := Vector3i(point.floor())
	if world.act(world.last_intent + 1, "place" if place else "mine", cell):
		if timed:
			accepted = Time.get_ticks_usec()
		terrain.refresh(cell)
	update_hud()
	return accepted

func update_hud() -> void:
	hud.text = "Mine the two amber blocks near x = 0. Craft a block and place it.\nWASD walk · Space jump · Left mine · C craft · Right place · F5 save · Esc release mouse\nOre %d   Blocks %d   Milestone %d" % world.inventory()
	if not can_save:
		hud.text += "\nExisting save could not be loaded. Saving disabled."

func persist() -> bool:
	if not can_save:
		return false
	var result := world.save_to(save_path)
	update_hud()
	hud.text += "\nSaved." if result == OK else "\nSave failed: " + error_string(result)
	return result == OK

func _notification(what: int) -> void:
	if what == NOTIFICATION_WM_CLOSE_REQUEST:
		if not can_save or persist():
			get_tree().quit()
