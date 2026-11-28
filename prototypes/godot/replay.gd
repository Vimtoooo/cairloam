extends SceneTree

const Trip := preload("res://trip.gd")
var trip := Trip.new()
var failed := false

func _initialize() -> void:
	run.call_deferred()

func check(condition: bool, message: String) -> void:
	if not condition:
		printerr(message)
		failed = true

func run() -> void:
	var args := OS.get_cmdline_user_args()
	if args.size() != 4:
		printerr("Expected run|reopen, fixture path, disposable save path, report path")
		quit(2)
		return
	var fixture = JSON.parse_string(FileAccess.get_file_as_string(args[1]))
	trip.save_path = args[2]
	root.add_child(trip)
	trip.set_physics_process(false)
	var world := trip.world
	var first := Vector3i(-1, world.height(-1, 1), 1)
	var second := Vector3i(0, world.height(0, 1), 1)
	if args[0] == "reopen":
		var report = JSON.parse_string(FileAccess.get_file_as_string(args[3]))
		check(trip.can_save and world.tile(first) == 3 and world.tile(second) == 0, "Reloaded blocks differ")
		check(world.player.is_equal_approx(Vector3(report.position[0], report.position[1], report.position[2])), "Reloaded position differs")
		write_report(args[3] + ".reopen", {"inventory": world.inventory()})
	elif args[0] == "run":
		var report := {"coordinates": [], "inventory_checkpoints": []}
		for row in fixture.coordinates:
			report.coordinates.append(world.address(row.position))
		for target in fixture.route_x:
			var arrived := false
			for tick in 550:
				await physics_frame
				var dx := float(target) + 0.5 - trip.body.position.x
				var walk := Vector3.ZERO if absf(dx) < 0.08 else Vector3(0, 0, -signf(dx))
				trip.move_player(walk, false, 1.0 / 60.0)
				if absf(dx) < 0.08 and trip.body.is_on_floor():
					arrived = true
					break
			check(arrived and trip.terrain.chunks.size() == 81, "Failed route stop at x=%s" % target)
			if not arrived:
				quit(1)
				return
		check(trip.persist(), "Could not commit the pre-mining baseline")
		for step in fixture.steps:
			match step.action:
				"mine":
					var cell := first if int(step.column[0]) == first.x else second
					trip.eye.look_at(Vector3(cell) + Vector3(0.5, 1, 0.5))
					trip.edit(false)
					await physics_frame
				"retry_previous":
					world.act(int(step.intent), "mine", first)
				"craft":
					world.act(int(step.intent), "craft", Vector3i.ZERO)
				"place_inside_player":
					world.act(int(step.intent), "place", Vector3i(world.player.floor()))
				"place_in_first_mined_cell":
					trip.eye.look_at(Vector3(first) + Vector3(0.5, 0, 0.5))
					trip.edit(true)
					await physics_frame
				"save_exit_and_reopen":
					check(trip.persist(), "Saving failed")
					break
			report.inventory_checkpoints.append(world.inventory())
		report.position = [world.player.x, world.player.y, world.player.z]
		write_report(args[3], report)
	else:
		check(false, "Unknown replay mode")
	quit(1 if failed else 0)

func write_report(path: String, report: Dictionary) -> void:
	var file := FileAccess.open(path, FileAccess.WRITE)
	if file == null:
		check(false, "Could not open report")
		return
	file.store_string(JSON.stringify(report))
