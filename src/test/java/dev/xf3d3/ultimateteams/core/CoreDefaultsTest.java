package dev.xf3d3.ultimateteams.core;

import de.themoep.minedown.adventure.MineDown;
import dev.xf3d3.ultimateteams.core.util.TeamOperationCoordinator;
import org.junit.jupiter.api.Test;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import static org.junit.jupiter.api.Assertions.*;

class CoreDefaultsTest {
    @Test void prestigeDefaultsExposeRequiredMemberProgression() throws Exception {
        String yaml=resource("prestige.yml");Matcher matcher=Pattern.compile("member-limit: (\\d+)").matcher(yaml);List<Integer> limits=new ArrayList<>();while(matcher.find())limits.add(Integer.parseInt(matcher.group(1)));
        assertEquals(List.of(6,8,8,10,10,12,12,14,14,16),limits);
        assertTrue(yaml.contains("maximum-level: 10"));assertTrue(yaml.contains("bank-capacity: 500000000"));
    }

    @Test void sqliteMigrationIsIdempotentAndRewardClaimIsUnique() throws Exception {
        try(Connection c=DriverManager.getConnection("jdbc:sqlite::memory:")){String ddl=resource("database/migrations/sqlite/V1__coreteams.sql")+resource("database/migrations/sqlite/V2__season_runs.sql");for(String statement:ddl.split(";")){if(!statement.isBlank())try(Statement s=c.createStatement()){s.execute(statement);}}for(String statement:ddl.split(";")){if(!statement.isBlank())try(Statement s=c.createStatement()){s.execute(statement);}}
            try(PreparedStatement s=c.prepareStatement("INSERT INTO coreteams_reward_jobs(id,team_id,prestige_level,reward_key,reward_type,recipient_uuid,recipient_name,payload_json,status,created_at) VALUES(?,?,?,?,?,?,?,?,?,?)")){for(int i=0;i<2;i++){s.setString(1,"id"+i);s.setInt(2,7);s.setInt(3,2);s.setString(4,"command-0");s.setString(5,"CONSOLE_COMMAND");s.setString(6,"uuid");s.setString(7,"leader");s.setString(8,"{}");s.setString(9,"PENDING");s.setLong(10,1);if(i==0)assertEquals(1,s.executeUpdate());else assertThrows(SQLException.class,s::executeUpdate);}}
            try(Statement s=c.createStatement();ResultSet r=s.executeQuery("SELECT COUNT(*) FROM coreteams_schema_version")){assertTrue(r.next());assertEquals(2,r.getInt(1));}
        }
    }

    @Test void onlyOneConcurrentHighValueOperationEnters() throws Exception {
        TeamOperationCoordinator coordinator=new TeamOperationCoordinator();ExecutorService pool=Executors.newFixedThreadPool(8);CountDownLatch start=new CountDownLatch(1);List<Future<Boolean>> futures=new ArrayList<>();for(int i=0;i<8;i++)futures.add(pool.submit(()->{start.await();return coordinator.tryAcquire(42);}));start.countDown();int winners=0;for(Future<Boolean> f:futures)if(f.get())winners++;assertEquals(1,winners);coordinator.release(42);assertTrue(coordinator.tryAcquire(42));pool.shutdownNow();
    }
    @Test void mysqlMigrationUsesPortableMySqlDdl() throws Exception {
        String ddl=resource("database/migrations/mysql/V1__coreteams.sql").toUpperCase();
        assertTrue(ddl.contains("CORETEAMS_PROGRESS"));assertTrue(ddl.contains("CORETEAMS_REWARD_JOBS"));assertTrue(ddl.contains("UNIQUE KEY REWARD_ONCE"));
        assertFalse(ddl.contains("AUTOINCREMENT"));assertFalse(ddl.contains("INSERT OR "));assertFalse(ddl.contains("CREATE INDEX IF NOT EXISTS"));
    }
    @Test void mineDownParsesAgainstPaperAdventureRuntime() {
        assertNotNull(assertDoesNotThrow(()->MineDown.parse("&bTeam Bank: &f100 &7/ &f500")));
        assertNotNull(assertDoesNotThrow(()->MineDown.parse("&8Team Prestige")));
        assertNotNull(assertDoesNotThrow(()->MineDown.parse("Use [/team prestige](bold) to continue")));
    }
    private static String resource(String path)throws Exception{try(InputStream in=CoreDefaultsTest.class.getClassLoader().getResourceAsStream(path)){assertNotNull(in,path);return new String(in.readAllBytes(),StandardCharsets.UTF_8);}}
}
