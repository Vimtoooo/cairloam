import com.badlogic.gdx.Input.Keys;

/** Context bits represent walking (1), inventory (2) and map (4). */
enum Bind {
    FORWARD("Forward",Keys.W,1), LEFT("Left",Keys.A,1), BACK("Backwards",Keys.S,1), RIGHT("Right",Keys.D,1),
    JUMP("Jump / swim",Keys.SPACE,1), SPRINT("Sprint / drop modifier",Keys.CONTROL_LEFT,1),
    CROUCH("Crouch / dive",Keys.SHIFT_LEFT,1),
    EAT("Use",Keys.G,1), HUNT("Attack / mine",Keys.H,1), PICK("Make pick",Keys.U,1),
    TOOL("Switch tool",Keys.T,1), COLLECT("Collect",Keys.F,1), DROP("Drop",Keys.Q,1),
    CRAFT("Craft",Keys.C,1), SAVE("Save solo",Keys.F5,1),
    RESTORE("Restore observatory",Keys.B,1), GUARD("Guard",Keys.V,1), JOURNAL("Journal",Keys.J,1), DETAILS("Details",Keys.F3,1),
    PACK("Pack",Keys.E,3), MAP("Map",Keys.M,5),
    SLOT1("Slot 1",Keys.NUM_1,3), SLOT2("Slot 2",Keys.NUM_2,3), SLOT3("Slot 3",Keys.NUM_3,3),
    SLOT4("Slot 4",Keys.NUM_4,3), SLOT5("Slot 5",Keys.NUM_5,3), SLOT6("Slot 6",Keys.NUM_6,3),
    SLOT7("Slot 7",Keys.NUM_7,3), SLOT8("Slot 8",Keys.NUM_8,3), SLOT9("Slot 9",Keys.NUM_9,3),
    RENAME("Rename cabinet",Keys.R,2), USES("Ingredient uses",Keys.U,2), LOCK("Lock slot",Keys.L,2),
    SPLIT("Split",Keys.SPACE,2), MOVE("Move",Keys.ENTER,2), FOCUS("Focus slot",Keys.TAB,2),
    QUICK("Quick transfer",Keys.SHIFT_LEFT,2), STORE("Chest modifier",Keys.CONTROL_LEFT,2),
    CENTER("Center",Keys.HOME,4), ZOOM("Zoom in",Keys.EQUALS,4), PLUS("Alternate zoom in",Keys.PLUS,4),
    OUT("Zoom out",Keys.MINUS,4), FAST("Fast pan",Keys.SHIFT_LEFT,4),
    WEST("Pan left",Keys.LEFT,4), EAST("Pan right",Keys.RIGHT,4), NORTH("Pan up",Keys.UP,4), SOUTH("Pan down",Keys.DOWN,4),
    PIN("New pin",Keys.P,4), NEXT("Next pin",Keys.TAB,4), LABEL("Rename pin",Keys.R,4),
    COLOR("Pin color",Keys.C,4), TRACK("Track pin",Keys.T,4), DELETE("Delete pin",Keys.FORWARD_DEL,4),
    SHARE("Share pin",Keys.S,4), FERRY("Link ferry",Keys.F,4);

    final String label;
    final int initial,contexts;
    Bind(String label,int initial,int contexts) {
        this.label=label;
        this.initial=initial;
        this.contexts=contexts;
    }
    private static final Bind[] SLOTS={SLOT1,SLOT2,SLOT3,SLOT4,SLOT5,SLOT6,SLOT7,SLOT8,SLOT9};
    static Bind slot(int index) { return SLOTS[index]; }
}
