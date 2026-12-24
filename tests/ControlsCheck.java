final class ControlsCheck {
    static void check(boolean ok,String reason) { if (!ok) throw new AssertionError(reason); }
    public static void main(String[] args) throws Exception {
        var input=new PlayActions();
        check(!input.mine(true,true,0,true) && !input.mine(false,true,0,false),"attack leaked into wall");
        check(input.mine(true,true,0,false) && !input.mine(false,true,1,false),"slot change");
        input.cancel();
        check(!input.mine(false,true,1,false),"menu resumed mining");
        var w=SettlementCheck.world();
        var h=w.meadow.hares[0];
        var aim=new PlayActions.Aim(null,h);
        check(aim.living() && !aim.use(w) && h.alive(),"right click killed hare");
        System.out.println("Controls passed");
    }
}
