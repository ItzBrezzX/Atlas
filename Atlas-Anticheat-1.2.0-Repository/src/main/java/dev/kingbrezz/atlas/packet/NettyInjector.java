package dev.kingbrezz.atlas.packet;

import dev.kingbrezz.atlas.Atlas;
import dev.kingbrezz.atlas.check.Check;
import dev.kingbrezz.atlas.data.PlayerData;
import io.netty.channel.Channel;
import io.netty.channel.ChannelDuplexHandler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelPromise;
import org.bukkit.entity.Player;

public final class NettyInjector {
    private final Atlas plugin;
    private volatile int packetLimit=300;
    public NettyInjector(Atlas p){plugin=p;reload();}
    public void reload(){packetLimit=plugin.config.main().getInt("connection.packet-spam-threshold",300);}
    public boolean inject(Player p){
        try{
            Object handle=p.getClass().getMethod("getHandle").invoke(p);
            Object conn=find(handle,"playerConnection","connection","b");
            Object net=find(conn,"networkManager","connection","a");
            Channel ch=(Channel)find(net,"channel","k","m");
            if(ch==null||ch.pipeline().get("atlas_firewall")!=null)return false;
            ch.pipeline().addBefore("packet_handler","atlas_firewall",new Handler(p));
            return true;
        }catch(Throwable t){return false;} // fallback: event-based engine still active
    }
    public void uninject(Player p){
        try{Object handle=p.getClass().getMethod("getHandle").invoke(p);Object conn=find(handle,"playerConnection","connection","b");Object net=find(conn,"networkManager","connection","a");Channel ch=(Channel)find(net,"channel","k","m");if(ch!=null&&ch.pipeline().get("atlas_firewall")!=null)ch.pipeline().remove("atlas_firewall");}catch(Throwable ignored){}
    }
    private Object find(Object o,String... names){for(String n:names){try{var f=o.getClass().getField(n);return f.get(o);}catch(Throwable ignored){}try{var f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}catch(Throwable ignored){}}return null;}
    private final class Handler extends ChannelDuplexHandler {
        private final Player p; Handler(Player p){this.p=p;}
        @Override public void channelRead(ChannelHandlerContext ctx,Object msg){
            PlayerData d=plugin.players.get(p);
            if(d!=null){
                d.lastPacket=System.currentTimeMillis();
                int n=d.packetsSec.incrementAndGet();
                String cn=msg.getClass().getSimpleName();
                int limit=packetLimit;
                if(n>limit){
                    final int packetCount=n;
                    plugin.scheduler.player(p,()->{
                        Check pf=plugin.registry.get("PacketFlood");
                        if(pf!=null&&d!=null)pf.flag(d,"packets/s="+packetCount);
                        if(packetCount>limit*2){
                            Check cr=plugin.registry.get("Crasher");
                            if(cr!=null&&d!=null)cr.flag(d,"flood x2");
                        }
                        p.kickPlayer("Atlas: packet flood");
                    });
                    return;
                }
                if(cn.contains("Flying")||cn.contains("Position")||cn.contains("Look")){
                    // reflective bad-packet firewall: NaN / out-of-world handled by event engine; here rate only
                }
            }
            try{ctx.fireChannelRead(msg);}catch(Throwable t){/* drop malformed */}
        }
        @Override public void write(ChannelHandlerContext ctx,Object msg,ChannelPromise promise){ctx.write(msg,promise);}
    }
}
