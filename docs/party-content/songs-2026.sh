#!/bin/bash
# 2026년 노래 68곡 운영 반영.  check = 읽기만,  apply = 백업 후 등록
set -euo pipefail
cd "$(dirname "$0")"
BACKUP_DIR=${BACKUP_DIR:-/root/backup}
db(){ docker exec -i quiz-db sh -c 'exec mariadb --default-character-set=utf8mb4 -uroot -p"$MYSQL_ROOT_PASSWORD" "$@" song' sh "$@"; }
check(){ db -t <<'SQL'
CREATE TEMPORARY TABLE n (artist VARCHAR(255), title VARCHAR(255), yt VARCHAR(30)) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
INSERT INTO n VALUES
('IVE','BANG BANG','JbmK02xH3jw'),
('IVE','BLACKHOLE','HxIicrMaCVY'),
('IVE','Looks Can Kill','eWEDcMHDdJY'),
('악동뮤지션','기쁨, 슬픔, 아름다운 마음','0nFffgpjs1A'),
('악동뮤지션','소문의 낙원','MePc3CCGX-s'),
('아이오아이','갑자기','Ulyes7pJRLk'),
('소연','퇴사할게여','SEU4gUmXxrk'),
('머무르','꿈꾸던 어른이 되었나요?','uQ_f4Jswwrk'),
('키키','404 (New Era)','1iGNQApUJuI'),
('키키','Pop Off Pop Off','sigoXkCIzsY'),
('코르티스','REDRED','ZF49-rKzTLk'),
('A2O','NEON','w4wLXdrl_rg'),
('하츠투하츠','RUDE!','-sl_uVo6WiE'),
('하츠투하츠','Lemon Tang','AjBn-3tV4x0'),
('아일릿','It''s Me','P0odkgzbqw0'),
('아일릿','체포하겠어','bSavDIXZPJg'),
('리센느','With','tqFKapXww0U'),
('리센느','Pretty Girl','nKXaPcr9Kp4'),
('리센느','백화요란','re8HXvsK3xM'),
('리센느','Runaway','ME9D8oQYrqk'),
('리센느','Finest Thing','vBtlj4d-OZA'),
('에스파','LEMONADE','4l1vwPlgoNo'),
('에스파','WDA','BuZuWGJuA68'),
('빅뱅','BiiiG','q4vSowb27xU'),
('빅뱅','기립','6vVvj0Gp4_M'),
('최예나','캐치 캐치','ut-NBrrVUhY'),
('태연','만찬가','8i_8532Vjmk'),
('에이티즈','BAD','DGXiA_lHYfg'),
('BTS','SWIM','fPqpyKg9ZuU'),
('BTS','Body to Body','Pa0YmPUK5MM'),
('BTS','2.0','7xkIT-a6JUM'),
('BTS','Hooligan','bh856odA4ek'),
('코드 쿤스트','Love is Blind','WcWrqxbjMSg'),
('볼빨간사춘기','여름아 부탁해','93c8W1EDgWo'),
('NMIXX','Heavy Serenade','WPNxfUe16MI'),
('빅나티','노스탈지아','lCev6efEaY8'),
('김하온','TICK TOCK','Nx9pNz6-Wns'),
('진영','외사랑','K8LuRUBPJ3Q'),
('크러쉬','삐그덕','P9uWE81TXao'),
('아이유','Dear my crazy soulmate','VBQLwezHbf8'),
('아이유','이 별로부터','3kUy0NtkBZw'),
('소녀시대-효리수','Skibidi','x7VpgR0qv2I'),
('올데이프로젝트','CRASH','GJbGY8gMkL0'),
('BLACKPINK','GO','YlMStV8OYLQ'),
('르세라핌','BOOMPALA','AatDwQmB52M'),
('제니','Less than a Lover','po587BaQIyw'),
('순순희','눈을 감아도','9LLPiBlyWlw'),
('순순희','떠나가요, 떠나지마요','5jJHSlcimt8'),
('레드벨벳','Surfin'' Boy','_jNthplQeYI'),
('테이','끝사랑','HUBMveYNVQY'),
('나우아임영','KISS KISS KISS','GaXHx2LITsI'),
('김민석','사랑의 언어','iia7-963KDM'),
('웬디','Daydream','UKY1AaJfFWM'),
('프로미스나인','Vitamin ME','0QpnRwsp71A'),
('도경수','Guitarist','YO7WN9Q6M_E'),
('NCT WISH','Ode to Love','YRvRDhADyI4'),
('NCT WISH','I SPY','YKPo7k1-rdI'),
('보이넥스트도어','VIRAL','Phfxz5mdhuU'),
('보이넥스트도어','똑똑똑','hyHEoDgLtsg'),
('투모로우바이투게더','하루에 하루만 더','gNoOJj3_sOE'),
('투모로우바이투게더','Angel Bite','nKwNI5HNA18'),
('태양','LIVE FAST DIE SLOW','UKYhKAdJyWQ'),
('라이즈','Do your dance','of1LhNo-fps'),
('플레이브','Star Trace','uxpe8wF2iMw'),
('OXYNOVA','싹','QQUOL5vca6s'),
('Young K','Shut The Door','zLLVVYtSN_Q'),
('임영웅','또또','wX2APcQRrZk'),
('로이킴','Smile Boy','SmBmBYF46ZU');
SELECT 'genre (8 이어야 함)' AS item, COUNT(*) AS n FROM genre WHERE code IN ('IDOL','BALLAD','INDIE','BAND','RNB','HIPHOP','OST','TROT')
UNION ALL SELECT '이미 있는 곡(가수·제목 같음)', COUNT(*) FROM song s JOIN n ON n.artist=s.artist AND n.title=s.title
UNION ALL SELECT '운영 전체 곡', COUNT(*) FROM song;
SELECT id, title, artist, release_year, use_yn FROM song WHERE release_year = 2026 ORDER BY id;
SELECT s.id, s.title, s.artist, s.release_year, n.artist AS new_artist, n.title AS new_title, '겹침 의심' AS note
FROM song s JOIN n ON s.youtube_video_id=n.yt OR (s.title=n.title AND (s.release_year IS NULL OR s.release_year>=2026))
WHERE NOT (s.artist=n.artist AND s.title=n.title);
SQL
}
case "${1:-}" in
check) check; echo "CHECK DONE (바뀐 것 없음)";;
apply)
  [ "$(db -N -e "SELECT COUNT(*) FROM genre WHERE code IN ('IDOL','BALLAD','INDIE','BAND','RNB','HIPHOP','OST','TROT')")" = 8 ] || { echo "STOP: 장르 코드가 부족"; exit 1; }
  B=$BACKUP_DIR/song-before-2026songs-$(date +%Y%m%d-%H%M%S).sql.gz; mkdir -p "$BACKUP_DIR"
  docker exec quiz-db sh -c 'mariadb-dump -uroot -p"$MYSQL_ROOT_PASSWORD" --single-transaction --routines song' | gzip > "$B"
  chmod 600 "$B"; gunzip -c "$B" | tail -5 | grep -q 'Dump completed' || { echo "STOP: 백업이 불완전"; exit 1; }
  echo "backup: $B"
  M=$(db -N -e "SELECT COALESCE(MAX(id),0) FROM song"); echo "등록 전 max id: $M"
  db < songs-2026.sql
  db -t -e "SELECT COUNT(*) AS added, MIN(id) AS from_id, MAX(id) AS to_id, SUM(is_popular) AS popular FROM song WHERE id > $M; SELECT COUNT(*) AS answers FROM song_answer WHERE song_id > $M; SELECT COUNT(*) AS y2026 FROM song WHERE release_year=2026;"
  echo "APPLY DONE";;
*) echo "usage: $0 check|apply"; exit 2;;
esac
