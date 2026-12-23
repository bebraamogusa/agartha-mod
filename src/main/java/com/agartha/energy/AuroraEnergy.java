package com.agartha.energy;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Finite charge lives only in a placed resonator's saved BlockState. No ticking, capability, or global network. */
public final class AuroraEnergy {
    public static final int CAPACITY=4,FUEL_CHARGE=2;
    private static final int FLAGS=Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private AuroraEnergy(){}
    private record Change(BlockPos pos,BlockState before,BlockState after){}

    private static BlockState resonator(ServerLevel level,BlockPos pos){
        if(!level.isLoaded(pos))return null;
        BlockState s=level.getBlockState(pos);
        return s.is(AgarthaMachines.RESONATOR.get())?s:null;
    }

    /** -1 means no loaded resonator. */
    public static int charge(ServerLevel level,BlockPos pos){
        BlockState s=resonator(level,pos);return s==null?-1:s.getValue(ResonatorBlock.CHARGE);
    }

    /** Refuse fuel if its entire value would not fit. Caller consumes the item only after true. */
    public static boolean fuel(ServerLevel level,BlockPos pos){
        BlockState s=resonator(level,pos);
        if(s==null)return false;
        int n=s.getValue(ResonatorBlock.CHARGE);
        return n+FUEL_CHARGE<=CAPACITY && commit(level,List.of(edit(pos,s,n+FUEL_CHARGE)));
    }

    /** Charge available in the six immediately touching loaded resonators, not including the machine. */
    public static int available(ServerLevel level,BlockPos origin){
        int total=0;
        for(Direction d:Direction.values())total+=Math.max(0,charge(level,origin.relative(d)));
        return total;
    }

    /** All-or-nothing draw. Stable direction order, no chunk tickets, no deferred retry. */
    public static boolean spend(ServerLevel level,BlockPos origin,int cost){
        if(cost<=0)return false;
        int remaining=cost;List<Change> changes=new ArrayList<>(6);
        for(Direction d:Direction.values()){
            BlockPos p=origin.relative(d);
            BlockState s=resonator(level,p);if(s==null)continue;
            int n=s.getValue(ResonatorBlock.CHARGE),take=Math.min(remaining,n);
            if(take>0){changes.add(edit(p,s,n-take));remaining-=take;}
            if(remaining==0)break;
        }
        // Never debit a fraction if the complete operation cannot be paid for.
        return remaining==0 && commit(level,changes);
    }

    /** Send exactly one charge to the least-charged touching resonator (tie: fixed Direction order). */
    public static boolean transfer(ServerLevel level,BlockPos source){
        BlockState s=resonator(level,source);
        if(s==null||s.getValue(ResonatorBlock.CHARGE)==0)return false;
        BlockPos target=null;BlockState dest=null;int lowest=CAPACITY;
        for(Direction d:Direction.values()){
            BlockPos p=source.relative(d);BlockState n=resonator(level,p);
            if(n!=null && n.getValue(ResonatorBlock.CHARGE)<lowest){
                lowest=n.getValue(ResonatorBlock.CHARGE);target=p;dest=n;
            }
        }
        if(target==null)return false;
        return commit(level,List.of(edit(source,s,s.getValue(ResonatorBlock.CHARGE)-1),edit(target,dest,lowest+1)));
    }

    private static Change edit(BlockPos p,BlockState s,int charge){
        return new Change(p.immutable(),s,s.setValue(ResonatorBlock.CHARGE,charge));
    }

    // Runs synchronously on the server thread. Recheck all positions before committing.
    // These are pure state changes, with neighbor physics disabled, so no chained redstone or pistons.
    private static boolean commit(ServerLevel level,List<Change> changes){
        for(Change c:changes)if(!level.isLoaded(c.pos())||level.getBlockState(c.pos())!=c.before())return false;
        int applied=0;
        for(Change c:changes){
            if(!level.setBlock(c.pos(),c.after(),FLAGS)){
                for(int i=applied-1;i>=0;i--){
                    Change old=changes.get(i);
                    if(level.isLoaded(old.pos())&&level.getBlockState(old.pos())==old.after())
                        level.setBlock(old.pos(),old.before(),FLAGS);
                }
                return false;
            }
            applied++;
        }
        return true;
    }
}
