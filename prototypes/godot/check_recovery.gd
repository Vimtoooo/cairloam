extends SceneTree

const World := preload("res://world.gd")
const POSITION := Vector3(0.5, 7.0, 0.5)
const RESOURCE := Vector3i(-1, 6, 1)

class InterruptedWorld extends World:
	func _commit_save(_path: String) -> Error:
		# Terminate this disposable process after flush and close, before rename.
		print("InterruptedWorld reached pre-rename boundary")
		OS.kill(OS.get_process_id())
		return FAILED

func matches(world: World, mined: bool) -> bool:
	var count := int(mined)
	return (world.player == POSITION and world.last_intent == count
			and world.inventory() == [count, 0, 0]
			and world.tile(RESOURCE) == (0 if mined else 2))

func run_check(mode: String, path: String) -> bool:
	var world := World.new()
	match mode:
		"baseline":
			world.player = POSITION
			return world.save_to(path) == OK
		"interrupt":
			world = InterruptedWorld.new()
			if world.load_from(path) != OK or not world.act(1, "mine", RESOURCE):
				return false
			world.save_to(path)
			return false
		"recover":
			var pending := World.new()
			if pending.load_from(path + ".tmp") != OK or not matches(pending, true):
				return false
			if world.load_from(path) != OK or not matches(world, false):
				return false
			return world.act(1, "mine", RESOURCE) and world.save_to(path) == OK
		"verify_retry":
			return world.load_from(path) == OK and matches(world, true)
	return false

func _initialize() -> void:
	var args := OS.get_cmdline_user_args()
	var passed := args.size() == 2 and run_check(args[0], args[1])
	if not passed:
		printerr("Save recovery check failed: ", args)
	quit(0 if passed else 2)
