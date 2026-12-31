package dev.kingbrezz.atlas.system;

import dev.kingbrezz.atlas.Atlas;
import dev.kingbrezz.atlas.check.Check;
import dev.kingbrezz.atlas.data.PlayerData;
import java.io.File;
import java.io.FileWriter;
import java.io.PrintWriter;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

public final class LogManager {
    private final Atlas plugin;
    private final ExecutorService io=Executors.newSingleThreadExecutor(r->{Thread t=new Thread(r,"Atlas-Log");t.setDaemon(true);return t;});
    private Connection conn; private boolean db;
    public LogManager(Atlas p){plugin=p;
        db=plugin.config.main().getBoolean("history.enabled",true);
        if(!db)return;
        io.submit(()->{try{
            String type=plugin.config.main().getString("history.database.type","H2").toUpperCase();
            if(type.equals("MYSQL")){conn=DriverManager.getConnection("jdbc:mysql://"+plugin.config.main().getString("history.database.host","localhost")+":"+plugin.config.main().getInt("history.database.port",3306)+"/"+plugin.config.main().getString("history.database.database","atlas")+"?useSSL=false&allowPublicKeyRetrieval=true",plugin.config.main().getString("history.database.username","root"),plugin.config.main().getString("history.database.password",""));}
            else{File dir=new File(plugin.getDataFolder(),"data");dir.mkdirs();conn=DriverManager.getConnection("jdbc:h2:file:"+new File(dir,"history").getAbsolutePath()+";AUTO_SERVER=FALSE");}
            try(Statement st=conn.createStatement()){st.execute("CREATE TABLE IF NOT EXISTS atlas_flags(id BIGINT AUTO_INCREMENT PRIMARY KEY,ts BIGINT,uuid VARCHAR(36),name VARCHAR(32),check_name VARCHAR(32),category VARCHAR(16),vl DOUBLE,verbose VARCHAR(255),ping BIGINT,tps DOUBLE,version VARCHAR(32),brand VARCHAR(128),server VARCHAR(64))");st.execute("CREATE TABLE IF NOT EXISTS atlas_punishments(id BIGINT AUTO_INCREMENT PRIMARY KEY,ts BIGINT,uuid VARCHAR(36),name VARCHAR(32),check_name VARCHAR(32),command VARCHAR(255),vl DOUBLE)");}
        }catch(SQLException e){plugin.getLogger().warning("History DB unavailable: "+e.getMessage());db=false;}});
    }
    private void file(String line){io.submit(()->{try{File f=new File(plugin.getDataFolder(),"violations.log");PrintWriter w=new PrintWriter(new FileWriter(f,true));w.println(line);w.close();}catch(Exception ignored){}});}
    public void flag(Check c,PlayerData d,String verbose){
        double vl=d.state(c.name).vl;long ping=d.ping;double tps=plugin.tick.tps();String v=verbose==null?"":verbose;
        file(System.currentTimeMillis()+" "+d.name+" "+c.name+" vl="+String.format("%.1f",vl)+" "+v);
        if(!db)return;
        io.submit(()->{if(conn==null)return;try(PreparedStatement ps=conn.prepareStatement("INSERT INTO atlas_flags(ts,uuid,name,check_name,category,vl,verbose,ping,tps,version,brand,server) VALUES(?,?,?,?,?,?,?,?,?,?,?,?)")){ps.setLong(1,System.currentTimeMillis());ps.setString(2,d.uuid.toString());ps.setString(3,d.name);ps.setString(4,c.name);ps.setString(5,c.category);ps.setDouble(6,vl);ps.setString(7,v.length()>255?v.substring(0,255):v);ps.setLong(8,ping);ps.setDouble(9,tps);ps.setString(10,d.version);ps.setString(11,d.brand);ps.setString(12,plugin.config.main().getString("settings.server-name","Atlas"));ps.executeUpdate();}catch(SQLException ignored){}});
    }
    public void punishment(Check c,PlayerData d,String cmd){
        file(System.currentTimeMillis()+" PUNISH "+d.name+" "+c.name+" "+cmd);
        if(!db)return;
        io.submit(()->{if(conn==null)return;try(PreparedStatement ps=conn.prepareStatement("INSERT INTO atlas_punishments(ts,uuid,name,check_name,command,vl) VALUES(?,?,?,?,?,?)")){ps.setLong(1,System.currentTimeMillis());ps.setString(2,d.uuid.toString());ps.setString(3,d.name);ps.setString(4,c.name);ps.setString(5,cmd.length()>255?cmd.substring(0,255):cmd);ps.setDouble(6,d.state(c.name).vl);ps.executeUpdate();}catch(SQLException ignored){}});
    }
    public void logs(String name,int page,Consumer<List<String>> out){
        if(!db){out.accept(List.of());return;}
        int per=plugin.config.main().getInt("history.entries-per-page",15);
        io.submit(()->{List<String> lines=new ArrayList<>();if(conn==null){out.accept(lines);return;}
            try(PreparedStatement ps=conn.prepareStatement("SELECT ts,check_name,vl,verbose FROM atlas_flags WHERE LOWER(name)=LOWER(?) ORDER BY ts DESC LIMIT ? OFFSET ?")){ps.setString(1,name);ps.setInt(2,per);ps.setInt(3,(page-1)*per);ResultSet rs=ps.executeQuery();while(rs.next())lines.add("&8[&7"+new java.text.SimpleDateFormat("MM-dd HH:mm").format(new java.util.Date(rs.getLong(1)))+"&8] &e"+rs.getString(2)+" &7vl:&e"+String.format("%.0f",rs.getDouble(3))+" &8"+rs.getString(4));}catch(SQLException ignored){}
            plugin.scheduler.sync(()->out.accept(lines));});
    }
    public void top(Consumer<List<String>> out){
        if(!db){out.accept(List.of());return;}
        io.submit(()->{List<String> lines=new ArrayList<>();if(conn==null){out.accept(lines);return;}
            try(Statement st=conn.createStatement()){ResultSet rs=st.executeQuery("SELECT name,SUM(vl) t FROM atlas_flags GROUP BY name ORDER BY t DESC LIMIT 10");int i=1;while(rs.next())lines.add("&8"+(i++)+". &e"+rs.getString(1)+" &7vl:&e"+String.format("%.0f",rs.getDouble(2)));}catch(SQLException ignored){}
            plugin.scheduler.sync(()->out.accept(lines));});
    }
    public void close(){io.submit(()->{try{if(conn!=null)conn.close();}catch(SQLException ignored){}});io.shutdown();}
}
