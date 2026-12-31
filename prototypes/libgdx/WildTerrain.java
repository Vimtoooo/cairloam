/** Generator 4. Every sample depends only on the signed seed and absolute block coordinates. */
final class WildTerrain {
    private final long seed;
    private final boolean regions, waterways, districts;
    // Generator 23 varies relief, groves and drainage while keeping old samples exact.
    boolean varied,wilderness,karst;
    int ridgeScale,groveScale,lakeX,lakeZ;
    double reliefGain,lakeRadius;
    void vary() {
        varied=true;
        ridgeScale=35+(int)(sample(0,0,81)*75);
        groveScale=20+(int)(sample(0,0,82)*52);
        reliefGain=.65+.75*sample(0,0,83);
        lakeX=13+(int)(7*sample(0,0,84));
        lakeZ=-35+(int)(7*sample(0,0,85));
        lakeRadius=8+4*sample(0,0,86);
    }
    RiverMap rivers;
    void rivers() { rivers=new RiverMap(this); java.util.Arrays.fill(cache,null); }
    int waterLevel(int x,int z) {
        var r=rivers==null?null:rivers.at(x,z);
        return r==null?6:r.level();
    }
    // Direct-mapped column cache. A collision only costs another sample.
    private final Column[] cache = new Column[256*256];
    record Column(int x,int z,int height,int material,int grass,int hollow,int ceiling,String region) {
        boolean waterSource() {
            return switch(region) {
                case "River","Lake","Reedfen","Swamp" -> true;
                default -> false;
            };
        }
    }

    WildTerrain(int seed,boolean regions,boolean waterways,boolean districts) {
        this.districts=districts;
        this.waterways=waterways;
        this.seed=mix(seed);
        this.regions=regions;
    }

    java.util.Random streams() { return new java.util.Random(seed ^ 0x321caf09L); }

    private static long mix(long v) {
        v = (v ^ (v >>> 30))*0xbf58476d1ce4e5b9L;
        v = (v ^ (v >>> 27))*0x94d049bb133111ebL;
        return v ^ (v >>> 31);
    }

    private double sample(int x,int z,int layer) {
        long value = seed + x*0x9e3779b97f4a7c15L + z*0xd1b54a32d192ed03L + layer*0x632be59bd9b4e019L;
        return (mix(value) >>> 11)*0x1.0p-53;
    }

    // Each nine-block plot owns one possible tree. A crown fits inside its plot
    // even when it crosses a mesh boundary. Cache empty plots as well.
    private record TreePlot(int plotX,int plotZ,int x,int z,int base,int trunk,boolean pine) {}
    private final TreePlot[] plots=new TreePlot[128*128];

    int tree(int x,int y,int z) {
        int px=Math.floorDiv(x,9), pz=Math.floorDiv(z,9);
        int slot=(px&127) | ((pz&127)<<7);
        TreePlot a=plots[slot];
        if (a==null || a.plotX!=px || a.plotZ!=pz) {
            boolean starter=px==-2 && pz==0;
            int cx=starter ? (varied?-16+(int)(sample(px,pz,16)*5):-14) : px*9+3+(int)(sample(px,pz,16)*3);
            int cz=starter ? (varied?4+(int)(sample(px,pz,17)*3):5) : pz*9+3+(int)(sample(px,pz,17)*3);
            var soil=at(cx,cz);
            boolean pine=soil.region.equals("Pine Forest");
            double density=switch(soil.region) {
                case "Pine Forest" -> .98;
                case "Flowering Meadow" -> .05;
                case "Swamp" -> .32;
                default -> varied?.06+1.12*noise(cx,cz,groveScale,45):.24+.65*noise(cx,cz,48,1);
            };
            boolean grows=starter || (Math.abs(cz)>=7 && Math.abs(cx)<510 && Math.abs(cz)<510
                && !soil.region.equals("River") && !soil.region.equals("Lake") && soil.material==TripWorld.SOIL && sample(px,pz,18)<density);
            int trunk=grows ? (pine?8:4)+(int)(sample(px,pz,19)*3) : 0;
            plots[slot]=a=new TreePlot(px,pz,cx,cz,soil.height,trunk,pine);
        }
        if (a.trunk==0) return 0;
        int dx=Math.abs(x-a.x), dz=Math.abs(z-a.z), dy=y-a.base;
        if (dx==0 && dz==0 && dy>0 && dy<=a.trunk) return TripWorld.WOOD;
        int layer=dy-a.trunk;
        if (a.pine) {
            int width=switch(layer) {
                case -5,-3 -> 8;
                case -4,-2,0 -> 2;
                case -1 -> 4;
                case 1 -> 1;
                case 2 -> 0;
                default -> -1;
            };
            return dx*dx+dz*dz<=width ? TripWorld.LEAVES : 0;
        }
        if (layer < -1 || layer > 2) return 0;
        int radius=layer==2 ? 1 : layer==1 ? 3 : 5;
        return dx*dx+dz*dz<=radius ? TripWorld.LEAVES : 0;
    }

    int ore(int x,int y,int z) {
        if (y!=-4 && y!=-11) return 0;
        double vein=sample(Math.floorDiv(x,3),Math.floorDiv(z,2),y);
        return vein<.12 ? (y==-4 ? TripWorld.COPPER : TripWorld.COBALT) : 0;
    }

    private static double smooth(double t) {
        t=Math.clamp(t,0,1);
        return t*t*(3-2*t);
    }

    private static double blend(double a,double b,double t) { return a+(b-a)*t; }

    private double noise(int x,int z,int size,int layer) {
        int i=Math.floorDiv(x,size), j=Math.floorDiv(z,size);
        double u=smooth((double)Math.floorMod(x,size)/size);
        double v=smooth((double)Math.floorMod(z,size)/size);
        return blend(blend(sample(i,j,layer),sample(i+1,j,layer),u),
            blend(sample(i,j+1,layer),sample(i+1,j+1,layer),u),v);
    }

    Column at(int x,int z) {
        int slot=(x&255) | ((z&255)<<8);
        var c=cache[slot];
        if (c==null || c.x!=x || c.z!=z) {
            c=generate(x,z);
            if(rivers!=null) c=rivers.carve(c);
            cache[slot]=c=wilderness?cover(c):c;
        }
        return c;
    }

    // Leave the teaching corridor, named districts and carved channels intact.
    private Column cover(Column c) {
        int x=c.x,z=c.z,h=c.height;
        if(!c.region.isEmpty() || Math.abs(z)<80+32*noise(x,z,40,91)) return c;
        double rain=noise(x,z,72,90);
        int material,grass;
        String region;
        if(h>=23) {
            region="Snowy Mountains";
            material=TripWorld.SHALE;
            grass=0xe2f4ffff;
        } else if(h<=8 && rain>.48) {
            region="Swamp";
            material=h<=6?TripWorld.CLAY:TripWorld.SOIL;
            grass=0x668247ff;
        } else if(h<7) return c;
        else if(rain<.34) {
            region="Desert";
            material=TripWorld.SAND;
            grass=0xebca81ff;
        } else if(rain>.58 || h>=17) {
            region="Pine Forest";
            material=TripWorld.SOIL;
            grass=0x427757ff;
        } else {
            region="Flowering Meadow";
            material=TripWorld.SOIL;
            grass=0x95c658ff;
        }
        if(c.material==TripWorld.AMBER || c.material==TripWorld.FLINT) material=c.material;
        return new Column(x,z,h,material,grass,c.hollow,c.ceiling,region);
    }

    boolean flower(int x,int z) {
        return wilderness && at(x,z).region.equals("Flowering Meadow") && sample(x,z,92)<.15;
    }

    private Column generate(int x,int z) {
        double moisture=noise(x,z,42,1);
        double relief=noise(x,z,varied?ridgeScale:74,2);
        double hills=noise(x,z,23,3);
        double crags=Math.abs(2*noise(x,z,36,4)-1);
        double wild=2+relief*relief*19+hills*6+noise(x,z,8,5)*3
            +smooth((relief-.38)*3)*crags*19;
        // Fractured rock towers above high plateaus.
        if (relief>.47) wild+=Math.floor(11*smooth((noise(x,z,6,6)-.66)*4));
        if(varied) wild=4+(wild-4)*reliefGain;
        // Blend a walkable approach into the surrounding terrain. Keep the teaching seams accessible.
        double path=6+smooth((x-20)/79.0)*8
            + (noise(x,0,18,7)-.5)*5*smooth((x-20)/15.0)*smooth((98-x)/15.0);
        double away=Math.max(Math.abs(z)-2,Math.max(-20-x,x-108));
        String region="";
        if (regions && away>10) {
            double district=noise(x,z,64,20);
            double approach=smooth((away-10)/24);
            if (district>.55) {
                double strength=approach*smooth((district-.55)*5);
                double shelf=12+4*Math.floor((hills*13+relief*18)/4);
                wild=blend(wild,shelf,strength);
                if (strength>.5) region="Sunstep Terraces";
            } else if (district<.45) {
                double strength=approach*smooth((.45-district)*5);
                wild=blend(wild,3+4*hills+3*crags,strength);
                if (strength>.5) region="Moss Hollow";
            }
        }
        double transition=varied ? 7+14*noise(x,z,32,40) : 16+moisture*26;
        int h=(int)Math.round(blend(path,wild,smooth(away/transition)));
        int grass=moisture<.34 ? 0xa5ac52ff : moisture<.61 ? 0x819e54ff : 0x478862ff;
        int kind=h>=17 || (x>=90 && x<=108 && Math.abs(z)<=2) ? TripWorld.SHALE : TripWorld.SOIL;
        if (region.equals("Sunstep Terraces")) kind=TripWorld.SHALE;
        if (region.equals("Moss Hollow")) {
            kind=TripWorld.SOIL;
            grass=hills>.5 ? 0x4c996cff : 0x367f62ff;
        }
        if (away>3) {
            double seam=noise(x,z,4,8);
            if (seam>.9) kind=TripWorld.AMBER;
            else if (seam<.085) kind=TripWorld.FLINT;
        }
        // Curving layers open into the hillside where the surface drops below their ceiling.
        int hollow=3+(int)(noise(x,z,32,9)*7);
        int ceiling=!karst && away>7 && Math.abs(noise(x,z,22,10)-.5)<.115 ? hollow+3 : hollow;
        if (h>=hollow && h<ceiling) {
            h=hollow-1;
            kind=TripWorld.SHALE;
        }
        if (waterways && Math.abs(z)>=12) {
            double river=rivers!=null?Double.POSITIVE_INFINITY:Math.abs(z-29-12*(noise(x,0,40,24)-.5));
            double lake=varied ? Math.hypot((x-lakeX)*.72,z-lakeZ)+4*(noise(x,z,8,25)-.5)+10-lakeRadius
                : Math.hypot((x-16)*.72,z+32)+2*(noise(x,z,6,25)-.5);
            if(varied && Math.abs(z)>32 && h<12 && noise(x,z,38,46)>.68)
                lake=Math.min(lake,10+(h-6)*.8+12*(.78-noise(x,z,38,46)));
            double shore=Math.min(river-3.5,lake-10);
            if (shore<6) {
                h=(int)Math.round(blend(6,h,smooth((shore-1)/5)));
                if (shore<0) {
                    region=river<4?"River":"Lake";
                    h=shore>-1.5?5:shore>-3?4:3;
                }
                kind=TripWorld.SOIL;
                ceiling=hollow;
            }
        }
        if (districts && away>54 && Math.abs(z)>48) {
            double exposure=noise(x,z,80,36)+.14*(moisture-.5);
            double fade=smooth((away-54)/24)*smooth((Math.abs(z)-48)/25.0);
            boolean marsh=exposure<.5;
            double strength=fade*smooth((Math.abs(exposure-.5)-.13)*6);
            h=(int)Math.round(blend(h,marsh?4+4*hills:21+3*Math.floor(3*hills),strength));
            if (strength>.65) {
                region=marsh?"Reedfen":"Windscar";
                grass=marsh?0x4c9881ff:0xa6a070ff;
                kind=marsh?(h<=6?TripWorld.CLAY:TripWorld.SOIL):TripWorld.SLATE;
            }
            if (h>=hollow && h<ceiling) ceiling=hollow;
        }
        return new Column(x,z,h,kind,grass,hollow,ceiling,region);
    }
}
