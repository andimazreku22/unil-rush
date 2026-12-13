-- Synthetic accounts and completed runs for the local demonstration.
CREATE TEMPORARY TABLE rush_seed_numbers (n INT PRIMARY KEY);
INSERT INTO rush_seed_numbers (n)
WITH digits AS (SELECT 0 d UNION ALL SELECT 1 UNION ALL SELECT 2 UNION ALL SELECT 3 UNION ALL SELECT 4 UNION ALL SELECT 5 UNION ALL SELECT 6 UNION ALL SELECT 7 UNION ALL SELECT 8 UNION ALL SELECT 9)
SELECT a.d + 10*b.d + 100*c.d + 1 FROM digits a CROSS JOIN digits b CROSS JOIN digits c;

START TRANSACTION;
INSERT IGNORE INTO players (player_id, username, faculty, password_hash, avatar)
SELECT CONCAT('00000000-0000-4000-8001-', LPAD(n,12,'0')), CONCAT('rushdemo', LPAD(n,4,'0')),
       ELT(MOD(n-1,7)+1,'HEC','SSP','LETTRES','FBM','FGSE','FDCA','FTSR'),
       '$2a$10$1ZSjUz1I4YHJpvq78T44Yu8FjyyjZjUtXcCM3buN8NtS08vtoapIm', 'default'
FROM rush_seed_numbers;

INSERT IGNORE INTO runs (run_id, player_id, day, warnings, score, status, defeat_cause)
SELECT CONCAT('00000000-0000-4000-8002-', LPAD(n,12,'0')), p.player_id,
       MOD(n-1,10)+1, IF(MOD(n,2)=0,3,0), MOD(n-1,10)*100,
       'LOST', IF(MOD(n,2)=0,'EXPELLED','FELL')
FROM rush_seed_numbers JOIN players p ON p.player_id = CONCAT('00000000-0000-4000-8001-',LPAD(n,12,'0'));

-- A completed day adds 100 points. Expulsion follows three warnings.
-- Do not add events to runs that already have a history.
INSERT IGNORE INTO run_events (event_id, run_id, event_type, day, score, warnings, status, defeat_cause, sequence_no)
SELECT CONCAT('00000000-0000-4000-8003-', LPAD(n*100+d.i,12,'0')), r.run_id,
       CASE WHEN d.i=1 THEN 'STARTED'
            WHEN d.i<=r.day THEN 'DAY_COMPLETED'
            WHEN r.defeat_cause='EXPELLED' AND d.i=r.day+1 THEN 'WARNING_LATE'
            WHEN r.defeat_cause='EXPELLED' THEN 'WARNING_CAUGHT'
            ELSE 'LOST' END,
       LEAST(d.i,r.day), (LEAST(d.i,r.day)-1)*100,
       IF(r.defeat_cause='EXPELLED',GREATEST(0,d.i-r.day),0),
       IF(d.i=r.day+IF(r.defeat_cause='EXPELLED',3,1),'LOST','IN_PROGRESS'),
       IF(d.i=r.day+IF(r.defeat_cause='EXPELLED',3,1),r.defeat_cause,NULL), d.i
FROM rush_seed_numbers JOIN runs r ON r.run_id=CONCAT('00000000-0000-4000-8002-', LPAD(n,12,'0'))
LEFT JOIN (SELECT DISTINCT run_id FROM run_events) existing ON existing.run_id=r.run_id
CROSS JOIN (SELECT 1 i UNION ALL SELECT 2 UNION ALL SELECT 3 UNION ALL SELECT 4 UNION ALL SELECT 5 UNION ALL SELECT 6 UNION ALL SELECT 7 UNION ALL SELECT 8 UNION ALL SELECT 9 UNION ALL SELECT 10 UNION ALL SELECT 11 UNION ALL SELECT 12 UNION ALL SELECT 13) d
WHERE existing.run_id IS NULL AND d.i <= r.day+IF(r.defeat_cause='EXPELLED',3,1);
COMMIT;
DROP TEMPORARY TABLE rush_seed_numbers;

SELECT 'players' AS table_name, COUNT(*) AS records, COUNT(DISTINCT player_id) AS unique_ids FROM players
UNION ALL SELECT 'runs', COUNT(*), COUNT(DISTINCT run_id) FROM runs
UNION ALL SELECT 'run_events', COUNT(*), COUNT(DISTINCT event_id) FROM run_events;
