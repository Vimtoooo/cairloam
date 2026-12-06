import com.badlogic.gdx.*;
import com.badlogic.gdx.graphics.*;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.scenes.scene2d.*;
import com.badlogic.gdx.scenes.scene2d.ui.*;
import com.badlogic.gdx.scenes.scene2d.utils.*;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.viewport.ExtendViewport;
import java.util.ArrayList;

/** A scrollable left panel with one keyboard focus order shared by every menu. */
final class HomeMenu {
    final Stage stage = new Stage(new ExtendViewport(960,600));
    final Skin skin = new Skin();
    final Table rows = new Table();
    final ScrollPane scroll;
    private final ArrayList<Actor> controls = new ArrayList<>();
    private Runnable back;

    HomeMenu() {
        var pixel = new Pixmap(1,1,Pixmap.Format.RGBA8888);
        pixel.setColor(Color.WHITE); pixel.fill();
        skin.add("pixel",new Texture(pixel)); pixel.dispose();
        var font = new BitmapFont();
        skin.add("font",font);
        var ink = Color.valueOf("fff1ce");
        var focused = skin.newDrawable("pixel",Color.valueOf("476154"));
        var button = new TextButton.TextButtonStyle();
        button.up = skin.newDrawable("pixel",Color.valueOf("263d38"));
        button.over = button.focused = focused;
        button.down = skin.newDrawable("pixel",Color.valueOf("76623e"));
        button.font = font; button.fontColor = ink;
        skin.add("default",button);
        skin.add("default",new Label.LabelStyle(font,ink));
        var input = new TextField.TextFieldStyle(font,ink,
            skin.newDrawable("pixel",ink),focused,button.up);
        input.focusedBackground = focused;
        skin.add("default",input);
        var root = new Table();
        root.setFillParent(true);
        root.left();
        stage.addActor(root);
        scroll = new ScrollPane(rows,new ScrollPane.ScrollPaneStyle());
        scroll.setScrollingDisabled(true,false);
        scroll.setFadeScrollBars(false);
        var panel = new Table();
        panel.background(skin.newDrawable("pixel",Color.valueOf("122923ed")));
        panel.pad(32);
        panel.add(scroll).grow();
        root.add(panel).width(374).growY();
        stage.addCaptureListener(new InputListener() {
            public boolean keyDown(InputEvent e,int key) {
                boolean backwards = key == Input.Keys.UP || (key == Input.Keys.TAB &&
                    (Gdx.input.isKeyPressed(Input.Keys.SHIFT_LEFT) || Gdx.input.isKeyPressed(Input.Keys.SHIFT_RIGHT)));
                if (key == Input.Keys.TAB || key == Input.Keys.DOWN || key == Input.Keys.UP) {
                    if (!controls.isEmpty()) focus(Math.floorMod(controls.indexOf(stage.getKeyboardFocus()) +
                        (backwards ? -1 : 1), controls.size()));
                } else if (key == Input.Keys.ENTER && stage.getKeyboardFocus() instanceof TextButton b) {
                    b.toggle();
                } else if (key == Input.Keys.ESCAPE && back != null) back.run();
                else return false;
                e.stop(); return true;
            }
        });
    }

    void page(String title,Runnable previous) {
        controls.clear(); rows.clearChildren(); rows.defaults().growX().spaceBottom(8);
        rows.left();
        back = previous;
        var header = new Label(title,skin);
        header.setFontScale(title.equals("CAIRLOAM") ? 3.3f : 1.9f);
        header.setColor(Color.valueOf("f8c578"));
        rows.add(header).padBottom(18).row();
        scroll.setScrollY(0);
        Gdx.input.setCursorCatched(false);
        Gdx.input.setInputProcessor(stage);
    }

    void note(String text) {
        Label label = new Label(text,skin);
        label.setWrap(true);
        rows.add(label).width(302).padBottom(6).row();
    }

    void button(String label,Runnable action) {
        var button = new TextButton(label,skin);
        button.getLabel().setAlignment(Align.left);
        button.padLeft(16);
        rows.add(button).minHeight(43).row();
        button.addListener(new ChangeListener() {
            public void changed(ChangeEvent event,Actor actor) { action.run(); }
        });
        register(button);
    }

    TextField field(String label,String initial) {
        note(label);
        var field = new TextField(initial,skin);
        field.setMaxLength(64); field.setFocusTraversal(false);
        rows.add(field).height(40).row();
        register(field);
        return field;
    }

    private void register(Actor actor) {
        controls.add(actor);
        if (controls.size() == 1) focus(0);
    }

    private void focus(int index) {
        Actor actor = controls.get(index);
        stage.setKeyboardFocus(actor);
        rows.validate();
        scroll.scrollTo(actor.getX(),actor.getY(),actor.getWidth(),actor.getHeight());
    }

    void draw() { stage.act(Math.min(Gdx.graphics.getDeltaTime(),.1f)); stage.draw(); }
    void dispose() { stage.dispose(); skin.dispose(); }
}
