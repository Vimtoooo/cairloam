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
                if (capture!=null) {
                    capture.accept(key);
                    e.stop();
                    return true;
                }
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

    java.util.function.IntConsumer capture;

    void page(String title,Runnable previous) {
        capture=null;
        controls.clear(); rows.clearChildren(); rows.defaults().growX().spaceBottom(8);
        rows.left();
        back = previous;
        if (title.equals("CAIRLOAM")) {
            var mark = new Image(wordmark());
            mark.setScaling(com.badlogic.gdx.utils.Scaling.fit);
            rows.add(mark).height(55).padBottom(22).row();
        } else {
            var header = new Label(title,skin);
            header.setFontScale(1.9f);
            header.setColor(Color.valueOf("f8c578"));
            rows.add(header).padBottom(18).row();
        }
        scroll.setScrollY(0);
        Gdx.input.setCursorCatched(false);
        Gdx.input.setInputProcessor(stage);
    }

    private Texture wordmark() {
        if (skin.has("wordmark",Texture.class)) return skin.get("wordmark",Texture.class);
        // Hand-cut capitals drawn at native pixel resolution with an amber bevel.
        int[][] letters = {
            {15,24,16,16,16,24,15}, {14,27,17,31,17,17,17}, {31,4,4,4,4,4,31},
            {30,17,17,30,20,18,17}, {16,16,16,16,16,16,31}, {14,27,17,17,17,27,14},
            {14,27,17,31,17,17,17}, {17,27,31,21,17,17,17}
        };
        var pixels = new Pixmap(48,9,Pixmap.Format.RGBA8888);
        for (int i=0;i<letters.length;i++) for (int row=0;row<7;row++) for (int col=0;col<5;col++) {
            if ((letters[i][row] & (16 >> col)) == 0) continue;
            int x=i*6+col;
            pixels.drawPixel(x,row+1,0x855b36ff);
            pixels.drawPixel(x,row,row<2 ? 0xffdfa0ff : 0xecba72ff);
        }
        var texture = new Texture(pixels);
        pixels.dispose();
        skin.add("wordmark",texture);
        return texture;
    }

    void note(String text) {
        Label label = new Label(text,skin);
        label.setWrap(true);
        rows.add(label).width(302).padBottom(6).row();
    }

    void button(String label,Runnable action) { button(label,action,43); }

    void button(String label,Runnable action,int height) {
        var button = new TextButton(label,skin);
        button.getLabel().setAlignment(Align.left);
        button.padLeft(16);
        rows.add(button).minHeight(height).row();
        button.addListener(new ChangeListener() {
            public void changed(ChangeEvent event,Actor actor) { action.run(); }
        });
        register(button);
    }

    void volume(String title,String key,int value,java.util.function.IntConsumer changed) {
        var label=new Label(title+"   "+value+"%",skin);
        rows.add(label).row();
        var style=new Slider.SliderStyle();
        style.background=skin.newDrawable("pixel",Color.valueOf("304942"));
        style.background.setMinHeight(8);
        style.knobBefore=skin.newDrawable("pixel",Color.valueOf("88c9ad"));
        style.knobBefore.setMinHeight(8);
        style.knob=skin.newDrawable("pixel",Color.valueOf("f8c578"));
        style.knob.setMinWidth(16); style.knob.setMinHeight(24);
        var slider=new Slider(0,100,1,false,style);
        slider.setName(key);
        slider.setValue(value);
        rows.add(slider).height(30).row();
        register(slider);
        var mute=new TextButton((value==0 ? "Unmute " : "Mute ")+title.toLowerCase(java.util.Locale.ROOT),skin);
        rows.add(mute).height(30).row();
        register(mute);
        slider.addListener(new InputListener() {
            public boolean keyDown(InputEvent event,int code) {
                if (code!=Input.Keys.LEFT && code!=Input.Keys.RIGHT) return false;
                slider.setValue(slider.getValue()+(code==Input.Keys.LEFT ? -10 : 10));
                return true;
            }
            public boolean touchDown(InputEvent event,float x,float y,int pointer,int button) {
                stage.setKeyboardFocus(slider);
                return false;
            }
        });
        slider.addListener(new com.badlogic.gdx.scenes.scene2d.utils.FocusListener() {
            public void keyboardFocusChanged(FocusEvent event,Actor actor,boolean focused) {
                label.setColor(focused ? Color.valueOf("f8c578") : Color.WHITE);
            }
        });
        if (stage.getKeyboardFocus()==slider) label.setColor(Color.valueOf("f8c578"));
        slider.addListener(new ChangeListener() {
            public void changed(ChangeEvent event,Actor actor) {
                int percent=Math.round(slider.getValue());
                label.setText(title+"   "+percent+"%");
                mute.setText((percent==0 ? "Unmute " : "Mute ")+title.toLowerCase(java.util.Locale.ROOT));
                changed.accept(percent);
            }
        });
        mute.addListener(new ChangeListener() {
            int previous=value>0 ? value : 100;
            public void changed(ChangeEvent event,Actor actor) {
                if (slider.getValue()>0) { previous=Math.round(slider.getValue()); slider.setValue(0); }
                else slider.setValue(previous);
            }
        });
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

    int focusIndex() { return controls.indexOf(stage.getKeyboardFocus()); }
    void restoreFocus(int index) {
        if (index>=0 && index<controls.size()) focus(index);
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
