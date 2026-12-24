import java.io.IOException;

final class RulesMenu {
    interface Save { void apply(WorldRules draft) throws IOException; }
    private final HomeMenu menu;
    private final WorldRules original;
    private WorldRules draft;
    private final boolean guest;
    private final Runnable back;
    private final Save save;
    RulesMenu(HomeMenu menu,WorldRules rules,boolean guest,Runnable back,Save save) {
        this.menu=menu; original=draft=rules; this.guest=guest; this.back=back; this.save=save;
    }
    void open() {
        menu.page(draft.title(),back);
        menu.note(draft.death());
        menu.note("Local "+draft.value(1)+"    Roaming "+draft.value(2));
        if (guest) menu.note("Only the host can change world rules.");
        else for (int i=0;i<4;i++) {
            int level=i;
            menu.button(WorldRules.LEVELS[i],()->preset(level),32);
        }
        menu.button(guest?"View rules":"Customize",this::customize);
        if (!guest && !draft.equals(original)) menu.button("Review changes",this::review);
        menu.button("Back",back);
    }
    private void preset(int level) {
        Runnable choose=()->{ draft=WorldRules.defaults(level,draft.revision()); open(); };
        if (!draft.custom()) { choose.run(); return; }
        menu.page("Replace custom rules?",this::open);
        menu.button("Use "+WorldRules.LEVELS[level],choose);
        menu.button("Cancel",this::open);
    }
    private void customize() {
        menu.page(draft.title(),this::open);
        for (int i=0;i<WorldRules.LABELS.length;i++) {
            int row=i;
            String label=WorldRules.LABELS[i]+"    "+draft.value(i);
            if (guest) menu.note(label);
            else menu.button(label,()->{ draft=draft.cycle(row); customize(); },32);
        }
        menu.note("Prowlers hunt in darkness from 19:00 to 06:00.");
        if (!guest) menu.button("Reset to preset",()->preset(draft.preset()),32);
        menu.button("Back",this::open,32);
    }
    private void review() {
        menu.page("Apply "+draft.title()+"?",this::open);
        for (int i=0;i<WorldRules.LABELS.length;i++) if (!original.value(i).equals(draft.value(i)))
            menu.note(WorldRules.LABELS[i]+"    "+original.value(i)+"  >  "+draft.value(i));
        menu.note(draft.death());
        menu.button("Apply",()->{
            try { save.apply(draft); back.run(); }
            catch (IOException ex) { menu.note(ex.getMessage()); }
        });
        menu.button("Cancel",back);
    }
}
