-- 2026년 발매곡 68곡 (2026-12-21). 멜론 월간 TOP100(2026-01~11)과 12-21 TOP100 에 든 곡 중 발매일이 2026년인 곡.
-- 여러 번 돌려도 된다: 같은 가수·제목이 있으면 건너뛴다. 장르는 code 로 찾는다(id 는 DB 마다 다를 수 있음).
-- mysql/mariadb --default-character-set=utf8mb4 -uroot -p song < docs/party-content/songs-2026.sql
SET NAMES utf8mb4;
START TRANSACTION;

-- 2026.02.09 최고 1위
INSERT INTO song (title, artist, start_time, play_duration, genre_id, release_year, is_solo, use_yn, youtube_video_id, is_youtube_valid, is_popular, created_at)
SELECT 'BANG BANG', 'IVE', 0, 177, g.id, 2026, 0, 'Y', 'JbmK02xH3jw', 1, 1, NOW() FROM genre g WHERE g.code = 'IDOL'
  AND NOT EXISTS (SELECT 1 FROM song s WHERE s.artist = 'IVE' AND s.title = 'BANG BANG');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, 'BANG BANG', 1, NOW() FROM song s WHERE s.artist = 'IVE' AND s.title = 'BANG BANG'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = 'BANG BANG');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '뱅뱅', 0, NOW() FROM song s WHERE s.artist = 'IVE' AND s.title = 'BANG BANG'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '뱅뱅');
-- 2026.02.23 최고 10위
INSERT INTO song (title, artist, start_time, play_duration, genre_id, release_year, is_solo, use_yn, youtube_video_id, is_youtube_valid, is_popular, created_at)
SELECT 'BLACKHOLE', 'IVE', 0, 195, g.id, 2026, 0, 'Y', 'HxIicrMaCVY', 1, 1, NOW() FROM genre g WHERE g.code = 'IDOL'
  AND NOT EXISTS (SELECT 1 FROM song s WHERE s.artist = 'IVE' AND s.title = 'BLACKHOLE');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, 'BLACKHOLE', 1, NOW() FROM song s WHERE s.artist = 'IVE' AND s.title = 'BLACKHOLE'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = 'BLACKHOLE');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '블랙홀', 0, NOW() FROM song s WHERE s.artist = 'IVE' AND s.title = 'BLACKHOLE'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '블랙홀');
-- 2026.10.19 최고 11위
INSERT INTO song (title, artist, start_time, play_duration, genre_id, release_year, is_solo, use_yn, youtube_video_id, is_youtube_valid, is_popular, created_at)
SELECT 'Looks Can Kill', 'IVE', 0, 196, g.id, 2026, 0, 'Y', 'eWEDcMHDdJY', 1, 1, NOW() FROM genre g WHERE g.code = 'IDOL'
  AND NOT EXISTS (SELECT 1 FROM song s WHERE s.artist = 'IVE' AND s.title = 'Looks Can Kill');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, 'Looks Can Kill', 1, NOW() FROM song s WHERE s.artist = 'IVE' AND s.title = 'Looks Can Kill'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = 'Looks Can Kill');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '룩스캔킬', 0, NOW() FROM song s WHERE s.artist = 'IVE' AND s.title = 'Looks Can Kill'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '룩스캔킬');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '룩스 캔 킬', 0, NOW() FROM song s WHERE s.artist = 'IVE' AND s.title = 'Looks Can Kill'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '룩스 캔 킬');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '룩캔킬', 0, NOW() FROM song s WHERE s.artist = 'IVE' AND s.title = 'Looks Can Kill'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '룩캔킬');
-- 2026.04.07 최고 1위
INSERT INTO song (title, artist, start_time, play_duration, genre_id, release_year, is_solo, use_yn, youtube_video_id, is_youtube_valid, is_popular, created_at)
SELECT '기쁨, 슬픔, 아름다운 마음', '악동뮤지션', 0, 277, g.id, 2026, 0, 'Y', '0nFffgpjs1A', 1, 1, NOW() FROM genre g WHERE g.code = 'BALLAD'
  AND NOT EXISTS (SELECT 1 FROM song s WHERE s.artist = '악동뮤지션' AND s.title = '기쁨, 슬픔, 아름다운 마음');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '기쁨, 슬픔, 아름다운 마음', 1, NOW() FROM song s WHERE s.artist = '악동뮤지션' AND s.title = '기쁨, 슬픔, 아름다운 마음'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '기쁨, 슬픔, 아름다운 마음');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '기쁨슬픔아름다운마음', 0, NOW() FROM song s WHERE s.artist = '악동뮤지션' AND s.title = '기쁨, 슬픔, 아름다운 마음'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '기쁨슬픔아름다운마음');
-- 2026.04.07 최고 1위
INSERT INTO song (title, artist, start_time, play_duration, genre_id, release_year, is_solo, use_yn, youtube_video_id, is_youtube_valid, is_popular, created_at)
SELECT '소문의 낙원', '악동뮤지션', 0, 219, g.id, 2026, 0, 'Y', 'MePc3CCGX-s', 1, 1, NOW() FROM genre g WHERE g.code = 'INDIE'
  AND NOT EXISTS (SELECT 1 FROM song s WHERE s.artist = '악동뮤지션' AND s.title = '소문의 낙원');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '소문의 낙원', 1, NOW() FROM song s WHERE s.artist = '악동뮤지션' AND s.title = '소문의 낙원'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '소문의 낙원');
-- 2026.05.19 최고 1위
INSERT INTO song (title, artist, start_time, play_duration, genre_id, release_year, is_solo, use_yn, youtube_video_id, is_youtube_valid, is_popular, created_at)
SELECT '갑자기', '아이오아이', 0, 195, g.id, 2026, 0, 'Y', 'Ulyes7pJRLk', 1, 1, NOW() FROM genre g WHERE g.code = 'IDOL'
  AND NOT EXISTS (SELECT 1 FROM song s WHERE s.artist = '아이오아이' AND s.title = '갑자기');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '갑자기', 1, NOW() FROM song s WHERE s.artist = '아이오아이' AND s.title = '갑자기'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '갑자기');
-- 2026.09.07 최고 1위
INSERT INTO song (title, artist, start_time, play_duration, genre_id, release_year, is_solo, use_yn, youtube_video_id, is_youtube_valid, is_popular, created_at)
SELECT '퇴사할게여', '소연', 0, 212, g.id, 2026, 1, 'Y', 'SEU4gUmXxrk', 1, 1, NOW() FROM genre g WHERE g.code = 'IDOL'
  AND NOT EXISTS (SELECT 1 FROM song s WHERE s.artist = '소연' AND s.title = '퇴사할게여');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '퇴사할게여', 1, NOW() FROM song s WHERE s.artist = '소연' AND s.title = '퇴사할게여'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '퇴사할게여');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '퇴사할게요', 0, NOW() FROM song s WHERE s.artist = '소연' AND s.title = '퇴사할게여'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '퇴사할게요');
-- 2026.06.23 최고 1위
INSERT INTO song (title, artist, start_time, play_duration, genre_id, release_year, is_solo, use_yn, youtube_video_id, is_youtube_valid, is_popular, created_at)
SELECT '꿈꾸던 어른이 되었나요?', '머무르', 0, 208, g.id, 2026, 0, 'Y', 'uQ_f4Jswwrk', 1, 1, NOW() FROM genre g WHERE g.code = 'BAND'
  AND NOT EXISTS (SELECT 1 FROM song s WHERE s.artist = '머무르' AND s.title = '꿈꾸던 어른이 되었나요?');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '꿈꾸던 어른이 되었나요?', 1, NOW() FROM song s WHERE s.artist = '머무르' AND s.title = '꿈꾸던 어른이 되었나요?'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '꿈꾸던 어른이 되었나요?');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '꿈꾸던 어른이 되었나요', 0, NOW() FROM song s WHERE s.artist = '머무르' AND s.title = '꿈꾸던 어른이 되었나요?'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '꿈꾸던 어른이 되었나요');
-- 2026.01.26 최고 2위
INSERT INTO song (title, artist, start_time, play_duration, genre_id, release_year, is_solo, use_yn, youtube_video_id, is_youtube_valid, is_popular, created_at)
SELECT '404 (New Era)', '키키', 0, 180, g.id, 2026, 0, 'Y', '1iGNQApUJuI', 1, 1, NOW() FROM genre g WHERE g.code = 'IDOL'
  AND NOT EXISTS (SELECT 1 FROM song s WHERE s.artist = '키키' AND s.title = '404 (New Era)');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '404 (New Era)', 1, NOW() FROM song s WHERE s.artist = '키키' AND s.title = '404 (New Era)'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '404 (New Era)');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '404', 0, NOW() FROM song s WHERE s.artist = '키키' AND s.title = '404 (New Era)'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '404');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '뉴에라', 0, NOW() FROM song s WHERE s.artist = '키키' AND s.title = '404 (New Era)'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '뉴에라');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, 'New Era', 0, NOW() FROM song s WHERE s.artist = '키키' AND s.title = '404 (New Era)'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = 'New Era');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '사공사', 0, NOW() FROM song s WHERE s.artist = '키키' AND s.title = '404 (New Era)'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '사공사');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '사백사', 0, NOW() FROM song s WHERE s.artist = '키키' AND s.title = '404 (New Era)'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '사백사');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '포오포', 0, NOW() FROM song s WHERE s.artist = '키키' AND s.title = '404 (New Era)'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '포오포');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '포제로포', 0, NOW() FROM song s WHERE s.artist = '키키' AND s.title = '404 (New Era)'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '포제로포');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '404 뉴에라', 0, NOW() FROM song s WHERE s.artist = '키키' AND s.title = '404 (New Era)'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '404 뉴에라');
-- 2026.08.10 최고 26위
INSERT INTO song (title, artist, start_time, play_duration, genre_id, release_year, is_solo, use_yn, youtube_video_id, is_youtube_valid, is_popular, created_at)
SELECT 'Pop Off Pop Off', '키키', 0, 142, g.id, 2026, 0, 'Y', 'sigoXkCIzsY', 1, 1, NOW() FROM genre g WHERE g.code = 'IDOL'
  AND NOT EXISTS (SELECT 1 FROM song s WHERE s.artist = '키키' AND s.title = 'Pop Off Pop Off');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, 'Pop Off Pop Off', 1, NOW() FROM song s WHERE s.artist = '키키' AND s.title = 'Pop Off Pop Off'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = 'Pop Off Pop Off');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '팝오프팝오프', 0, NOW() FROM song s WHERE s.artist = '키키' AND s.title = 'Pop Off Pop Off'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '팝오프팝오프');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '팝 오프 팝 오프', 0, NOW() FROM song s WHERE s.artist = '키키' AND s.title = 'Pop Off Pop Off'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '팝 오프 팝 오프');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '팝오프', 0, NOW() FROM song s WHERE s.artist = '키키' AND s.title = 'Pop Off Pop Off'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '팝오프');
-- 2026.04.20 최고 2위
INSERT INTO song (title, artist, start_time, play_duration, genre_id, release_year, is_solo, use_yn, youtube_video_id, is_youtube_valid, is_popular, created_at)
SELECT 'REDRED', '코르티스', 0, 163, g.id, 2026, 0, 'Y', 'ZF49-rKzTLk', 1, 1, NOW() FROM genre g WHERE g.code = 'IDOL'
  AND NOT EXISTS (SELECT 1 FROM song s WHERE s.artist = '코르티스' AND s.title = 'REDRED');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, 'REDRED', 1, NOW() FROM song s WHERE s.artist = '코르티스' AND s.title = 'REDRED'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = 'REDRED');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '레드레드', 0, NOW() FROM song s WHERE s.artist = '코르티스' AND s.title = 'REDRED'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '레드레드');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '레드 레드', 0, NOW() FROM song s WHERE s.artist = '코르티스' AND s.title = 'REDRED'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '레드 레드');
-- 2026.10.13 최고 2위
INSERT INTO song (title, artist, start_time, play_duration, genre_id, release_year, is_solo, use_yn, youtube_video_id, is_youtube_valid, is_popular, created_at)
SELECT 'NEON', 'A2O', 0, 208, g.id, 2026, 0, 'Y', 'w4wLXdrl_rg', 1, 1, NOW() FROM genre g WHERE g.code = 'IDOL'
  AND NOT EXISTS (SELECT 1 FROM song s WHERE s.artist = 'A2O' AND s.title = 'NEON');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, 'NEON', 1, NOW() FROM song s WHERE s.artist = 'A2O' AND s.title = 'NEON'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = 'NEON');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '네온', 0, NOW() FROM song s WHERE s.artist = 'A2O' AND s.title = 'NEON'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '네온');
-- 2026.02.20 최고 3위
INSERT INTO song (title, artist, start_time, play_duration, genre_id, release_year, is_solo, use_yn, youtube_video_id, is_youtube_valid, is_popular, created_at)
SELECT 'RUDE!', '하츠투하츠', 0, 200, g.id, 2026, 0, 'Y', '-sl_uVo6WiE', 1, 1, NOW() FROM genre g WHERE g.code = 'IDOL'
  AND NOT EXISTS (SELECT 1 FROM song s WHERE s.artist = '하츠투하츠' AND s.title = 'RUDE!');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, 'RUDE!', 1, NOW() FROM song s WHERE s.artist = '하츠투하츠' AND s.title = 'RUDE!'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = 'RUDE!');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '루드', 0, NOW() FROM song s WHERE s.artist = '하츠투하츠' AND s.title = 'RUDE!'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '루드');
-- 2026.06.22 최고 18위
INSERT INTO song (title, artist, start_time, play_duration, genre_id, release_year, is_solo, use_yn, youtube_video_id, is_youtube_valid, is_popular, created_at)
SELECT 'Lemon Tang', '하츠투하츠', 0, 163, g.id, 2026, 0, 'Y', 'AjBn-3tV4x0', 1, 1, NOW() FROM genre g WHERE g.code = 'IDOL'
  AND NOT EXISTS (SELECT 1 FROM song s WHERE s.artist = '하츠투하츠' AND s.title = 'Lemon Tang');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, 'Lemon Tang', 1, NOW() FROM song s WHERE s.artist = '하츠투하츠' AND s.title = 'Lemon Tang'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = 'Lemon Tang');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '레몬탱', 0, NOW() FROM song s WHERE s.artist = '하츠투하츠' AND s.title = 'Lemon Tang'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '레몬탱');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '레몬 탱', 0, NOW() FROM song s WHERE s.artist = '하츠투하츠' AND s.title = 'Lemon Tang'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '레몬 탱');
-- 2026.04.30 최고 3위
INSERT INTO song (title, artist, start_time, play_duration, genre_id, release_year, is_solo, use_yn, youtube_video_id, is_youtube_valid, is_popular, created_at)
SELECT 'It''s Me', '아일릿', 0, 139, g.id, 2026, 0, 'Y', 'P0odkgzbqw0', 1, 1, NOW() FROM genre g WHERE g.code = 'IDOL'
  AND NOT EXISTS (SELECT 1 FROM song s WHERE s.artist = '아일릿' AND s.title = 'It''s Me');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, 'It''s Me', 1, NOW() FROM song s WHERE s.artist = '아일릿' AND s.title = 'It''s Me'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = 'It''s Me');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '잇츠미', 0, NOW() FROM song s WHERE s.artist = '아일릿' AND s.title = 'It''s Me'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '잇츠미');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '잇츠 미', 0, NOW() FROM song s WHERE s.artist = '아일릿' AND s.title = 'It''s Me'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '잇츠 미');
-- 2026.10.26 최고 3위
INSERT INTO song (title, artist, start_time, play_duration, genre_id, release_year, is_solo, use_yn, youtube_video_id, is_youtube_valid, is_popular, created_at)
SELECT '체포하겠어', '아일릿', 0, 182, g.id, 2026, 0, 'Y', 'bSavDIXZPJg', 1, 1, NOW() FROM genre g WHERE g.code = 'IDOL'
  AND NOT EXISTS (SELECT 1 FROM song s WHERE s.artist = '아일릿' AND s.title = '체포하겠어');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '체포하겠어', 1, NOW() FROM song s WHERE s.artist = '아일릿' AND s.title = '체포하겠어'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '체포하겠어');
-- 2026.11.03 최고 3위
INSERT INTO song (title, artist, start_time, play_duration, genre_id, release_year, is_solo, use_yn, youtube_video_id, is_youtube_valid, is_popular, created_at)
SELECT 'With', '리센느', 0, 191, g.id, 2026, 0, 'Y', 'tqFKapXww0U', 1, 1, NOW() FROM genre g WHERE g.code = 'IDOL'
  AND NOT EXISTS (SELECT 1 FROM song s WHERE s.artist = '리센느' AND s.title = 'With');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, 'With', 1, NOW() FROM song s WHERE s.artist = '리센느' AND s.title = 'With'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = 'With');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '위드', 0, NOW() FROM song s WHERE s.artist = '리센느' AND s.title = 'With'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '위드');
-- 2026.07.08 최고 4위
INSERT INTO song (title, artist, start_time, play_duration, genre_id, release_year, is_solo, use_yn, youtube_video_id, is_youtube_valid, is_popular, created_at)
SELECT 'Pretty Girl', '리센느', 0, 211, g.id, 2026, 0, 'Y', 'nKXaPcr9Kp4', 1, 1, NOW() FROM genre g WHERE g.code = 'IDOL'
  AND NOT EXISTS (SELECT 1 FROM song s WHERE s.artist = '리센느' AND s.title = 'Pretty Girl');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, 'Pretty Girl', 1, NOW() FROM song s WHERE s.artist = '리센느' AND s.title = 'Pretty Girl'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = 'Pretty Girl');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '프리티걸', 0, NOW() FROM song s WHERE s.artist = '리센느' AND s.title = 'Pretty Girl'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '프리티걸');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '프리티 걸', 0, NOW() FROM song s WHERE s.artist = '리센느' AND s.title = 'Pretty Girl'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '프리티 걸');
-- 2026.11.03 최고 10위
INSERT INTO song (title, artist, start_time, play_duration, genre_id, release_year, is_solo, use_yn, youtube_video_id, is_youtube_valid, is_popular, created_at)
SELECT '백화요란', '리센느', 0, 211, g.id, 2026, 0, 'Y', 're8HXvsK3xM', 1, 1, NOW() FROM genre g WHERE g.code = 'IDOL'
  AND NOT EXISTS (SELECT 1 FROM song s WHERE s.artist = '리센느' AND s.title = '백화요란');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '백화요란', 1, NOW() FROM song s WHERE s.artist = '리센느' AND s.title = '백화요란'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '백화요란');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, 'Inside Out', 0, NOW() FROM song s WHERE s.artist = '리센느' AND s.title = '백화요란'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = 'Inside Out');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '인사이드아웃', 0, NOW() FROM song s WHERE s.artist = '리센느' AND s.title = '백화요란'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '인사이드아웃');
-- 2026.04.08 최고 27위
INSERT INTO song (title, artist, start_time, play_duration, genre_id, release_year, is_solo, use_yn, youtube_video_id, is_youtube_valid, is_popular, created_at)
SELECT 'Runaway', '리센느', 0, 182, g.id, 2026, 0, 'Y', 'ME9D8oQYrqk', 1, 1, NOW() FROM genre g WHERE g.code = 'IDOL'
  AND NOT EXISTS (SELECT 1 FROM song s WHERE s.artist = '리센느' AND s.title = 'Runaway');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, 'Runaway', 1, NOW() FROM song s WHERE s.artist = '리센느' AND s.title = 'Runaway'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = 'Runaway');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '런어웨이', 0, NOW() FROM song s WHERE s.artist = '리센느' AND s.title = 'Runaway'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '런어웨이');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '러너웨이', 0, NOW() FROM song s WHERE s.artist = '리센느' AND s.title = 'Runaway'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '러너웨이');
-- 2026.11.03 최고 42위
INSERT INTO song (title, artist, start_time, play_duration, genre_id, release_year, is_solo, use_yn, youtube_video_id, is_youtube_valid, is_popular, created_at)
SELECT 'Finest Thing', '리센느', 0, 141, g.id, 2026, 0, 'Y', 'vBtlj4d-OZA', 1, 1, NOW() FROM genre g WHERE g.code = 'IDOL'
  AND NOT EXISTS (SELECT 1 FROM song s WHERE s.artist = '리센느' AND s.title = 'Finest Thing');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, 'Finest Thing', 1, NOW() FROM song s WHERE s.artist = '리센느' AND s.title = 'Finest Thing'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = 'Finest Thing');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '파이니스트씽', 0, NOW() FROM song s WHERE s.artist = '리센느' AND s.title = 'Finest Thing'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '파이니스트씽');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '파이니스트 띵', 0, NOW() FROM song s WHERE s.artist = '리센느' AND s.title = 'Finest Thing'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '파이니스트 띵');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '파이니스트띵', 0, NOW() FROM song s WHERE s.artist = '리센느' AND s.title = 'Finest Thing'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '파이니스트띵');
-- 2026.05.29 최고 4위
INSERT INTO song (title, artist, start_time, play_duration, genre_id, release_year, is_solo, use_yn, youtube_video_id, is_youtube_valid, is_popular, created_at)
SELECT 'LEMONADE', '에스파', 0, 187, g.id, 2026, 0, 'Y', '4l1vwPlgoNo', 1, 1, NOW() FROM genre g WHERE g.code = 'IDOL'
  AND NOT EXISTS (SELECT 1 FROM song s WHERE s.artist = '에스파' AND s.title = 'LEMONADE');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, 'LEMONADE', 1, NOW() FROM song s WHERE s.artist = '에스파' AND s.title = 'LEMONADE'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = 'LEMONADE');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '레모네이드', 0, NOW() FROM song s WHERE s.artist = '에스파' AND s.title = 'LEMONADE'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '레모네이드');
-- 2026.05.11 최고 18위
INSERT INTO song (title, artist, start_time, play_duration, genre_id, release_year, is_solo, use_yn, youtube_video_id, is_youtube_valid, is_popular, created_at)
SELECT 'WDA', '에스파', 0, 174, g.id, 2026, 0, 'Y', 'BuZuWGJuA68', 1, 1, NOW() FROM genre g WHERE g.code = 'IDOL'
  AND NOT EXISTS (SELECT 1 FROM song s WHERE s.artist = '에스파' AND s.title = 'WDA');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, 'WDA', 1, NOW() FROM song s WHERE s.artist = '에스파' AND s.title = 'WDA'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = 'WDA');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '더블유디에이', 0, NOW() FROM song s WHERE s.artist = '에스파' AND s.title = 'WDA'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '더블유디에이');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, 'Whole Different Animal', 0, NOW() FROM song s WHERE s.artist = '에스파' AND s.title = 'WDA'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = 'Whole Different Animal');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '홀디퍼런트애니멀', 0, NOW() FROM song s WHERE s.artist = '에스파' AND s.title = 'WDA'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '홀디퍼런트애니멀');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '홀 디퍼런트 애니멀', 0, NOW() FROM song s WHERE s.artist = '에스파' AND s.title = 'WDA'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '홀 디퍼런트 애니멀');
-- 2026.08.19 최고 5위
INSERT INTO song (title, artist, start_time, play_duration, genre_id, release_year, is_solo, use_yn, youtube_video_id, is_youtube_valid, is_popular, created_at)
SELECT 'BiiiG', '빅뱅', 0, 165, g.id, 2026, 0, 'Y', 'q4vSowb27xU', 1, 1, NOW() FROM genre g WHERE g.code = 'IDOL'
  AND NOT EXISTS (SELECT 1 FROM song s WHERE s.artist = '빅뱅' AND s.title = 'BiiiG');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, 'BiiiG', 1, NOW() FROM song s WHERE s.artist = '빅뱅' AND s.title = 'BiiiG'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = 'BiiiG');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '빅', 0, NOW() FROM song s WHERE s.artist = '빅뱅' AND s.title = 'BiiiG'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '빅');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, 'big', 0, NOW() FROM song s WHERE s.artist = '빅뱅' AND s.title = 'BiiiG'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = 'big');
-- 2026.11.20 최고 15위
INSERT INTO song (title, artist, start_time, play_duration, genre_id, release_year, is_solo, use_yn, youtube_video_id, is_youtube_valid, is_popular, created_at)
SELECT '기립', '빅뱅', 0, 165, g.id, 2026, 0, 'Y', '6vVvj0Gp4_M', 1, 1, NOW() FROM genre g WHERE g.code = 'IDOL'
  AND NOT EXISTS (SELECT 1 FROM song s WHERE s.artist = '빅뱅' AND s.title = '기립');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '기립', 1, NOW() FROM song s WHERE s.artist = '빅뱅' AND s.title = '기립'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '기립');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, 'GiiiRIP', 0, NOW() FROM song s WHERE s.artist = '빅뱅' AND s.title = '기립'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = 'GiiiRIP');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '기립박수', 0, NOW() FROM song s WHERE s.artist = '빅뱅' AND s.title = '기립'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '기립박수');
-- 2026.03.11 최고 6위
INSERT INTO song (title, artist, start_time, play_duration, genre_id, release_year, is_solo, use_yn, youtube_video_id, is_youtube_valid, is_popular, created_at)
SELECT '캐치 캐치', '최예나', 0, 181, g.id, 2026, 1, 'Y', 'ut-NBrrVUhY', 1, 1, NOW() FROM genre g WHERE g.code = 'IDOL'
  AND NOT EXISTS (SELECT 1 FROM song s WHERE s.artist = '최예나' AND s.title = '캐치 캐치');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '캐치 캐치', 1, NOW() FROM song s WHERE s.artist = '최예나' AND s.title = '캐치 캐치'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '캐치 캐치');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '캐치캐치', 0, NOW() FROM song s WHERE s.artist = '최예나' AND s.title = '캐치 캐치'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '캐치캐치');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, 'catch catch', 0, NOW() FROM song s WHERE s.artist = '최예나' AND s.title = '캐치 캐치'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = 'catch catch');
-- 2026.06.29 최고 7위
INSERT INTO song (title, artist, start_time, play_duration, genre_id, release_year, is_solo, use_yn, youtube_video_id, is_youtube_valid, is_popular, created_at)
SELECT '만찬가', '태연', 0, 219, g.id, 2026, 1, 'Y', '8i_8532Vjmk', 1, 1, NOW() FROM genre g WHERE g.code = 'BALLAD'
  AND NOT EXISTS (SELECT 1 FROM song s WHERE s.artist = '태연' AND s.title = '만찬가');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '만찬가', 1, NOW() FROM song s WHERE s.artist = '태연' AND s.title = '만찬가'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '만찬가');
-- 2026.06.26 최고 7위
INSERT INTO song (title, artist, start_time, play_duration, genre_id, release_year, is_solo, use_yn, youtube_video_id, is_youtube_valid, is_popular, created_at)
SELECT 'BAD', '에이티즈', 0, 156, g.id, 2026, 0, 'Y', 'DGXiA_lHYfg', 1, 1, NOW() FROM genre g WHERE g.code = 'IDOL'
  AND NOT EXISTS (SELECT 1 FROM song s WHERE s.artist = '에이티즈' AND s.title = 'BAD');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, 'BAD', 1, NOW() FROM song s WHERE s.artist = '에이티즈' AND s.title = 'BAD'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = 'BAD');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '배드', 0, NOW() FROM song s WHERE s.artist = '에이티즈' AND s.title = 'BAD'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '배드');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '뱃', 0, NOW() FROM song s WHERE s.artist = '에이티즈' AND s.title = 'BAD'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '뱃');
-- 2026.03.20 최고 8위
INSERT INTO song (title, artist, start_time, play_duration, genre_id, release_year, is_solo, use_yn, youtube_video_id, is_youtube_valid, is_popular, created_at)
SELECT 'SWIM', 'BTS', 0, 159, g.id, 2026, 0, 'Y', 'fPqpyKg9ZuU', 1, 1, NOW() FROM genre g WHERE g.code = 'IDOL'
  AND NOT EXISTS (SELECT 1 FROM song s WHERE s.artist = 'BTS' AND s.title = 'SWIM');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, 'SWIM', 1, NOW() FROM song s WHERE s.artist = 'BTS' AND s.title = 'SWIM'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = 'SWIM');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '스윔', 0, NOW() FROM song s WHERE s.artist = 'BTS' AND s.title = 'SWIM'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '스윔');
-- 2026.03.20 최고 16위
INSERT INTO song (title, artist, start_time, play_duration, genre_id, release_year, is_solo, use_yn, youtube_video_id, is_youtube_valid, is_popular, created_at)
SELECT 'Body to Body', 'BTS', 0, 190, g.id, 2026, 0, 'Y', 'Pa0YmPUK5MM', 1, 1, NOW() FROM genre g WHERE g.code = 'IDOL'
  AND NOT EXISTS (SELECT 1 FROM song s WHERE s.artist = 'BTS' AND s.title = 'Body to Body');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, 'Body to Body', 1, NOW() FROM song s WHERE s.artist = 'BTS' AND s.title = 'Body to Body'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = 'Body to Body');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '바디투바디', 0, NOW() FROM song s WHERE s.artist = 'BTS' AND s.title = 'Body to Body'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '바디투바디');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '바디 투 바디', 0, NOW() FROM song s WHERE s.artist = 'BTS' AND s.title = 'Body to Body'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '바디 투 바디');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '보디투보디', 0, NOW() FROM song s WHERE s.artist = 'BTS' AND s.title = 'Body to Body'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '보디투보디');
-- 2026.03.20 최고 33위
INSERT INTO song (title, artist, start_time, play_duration, genre_id, release_year, is_solo, use_yn, youtube_video_id, is_youtube_valid, is_popular, created_at)
SELECT '2.0', 'BTS', 0, 170, g.id, 2026, 0, 'Y', '7xkIT-a6JUM', 1, 1, NOW() FROM genre g WHERE g.code = 'IDOL'
  AND NOT EXISTS (SELECT 1 FROM song s WHERE s.artist = 'BTS' AND s.title = '2.0');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '2.0', 1, NOW() FROM song s WHERE s.artist = 'BTS' AND s.title = '2.0'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '2.0');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '투포인트오', 0, NOW() FROM song s WHERE s.artist = 'BTS' AND s.title = '2.0'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '투포인트오');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '이쩜영', 0, NOW() FROM song s WHERE s.artist = 'BTS' AND s.title = '2.0'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '이쩜영');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '이점영', 0, NOW() FROM song s WHERE s.artist = 'BTS' AND s.title = '2.0'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '이점영');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '투쩜오', 0, NOW() FROM song s WHERE s.artist = 'BTS' AND s.title = '2.0'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '투쩜오');
-- 2026.03.20 최고 44위
INSERT INTO song (title, artist, start_time, play_duration, genre_id, release_year, is_solo, use_yn, youtube_video_id, is_youtube_valid, is_popular, created_at)
SELECT 'Hooligan', 'BTS', 0, 183, g.id, 2026, 0, 'Y', 'bh856odA4ek', 1, 1, NOW() FROM genre g WHERE g.code = 'IDOL'
  AND NOT EXISTS (SELECT 1 FROM song s WHERE s.artist = 'BTS' AND s.title = 'Hooligan');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, 'Hooligan', 1, NOW() FROM song s WHERE s.artist = 'BTS' AND s.title = 'Hooligan'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = 'Hooligan');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '훌리건', 0, NOW() FROM song s WHERE s.artist = 'BTS' AND s.title = 'Hooligan'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '훌리건');
-- 2026.12.03 최고 9위
INSERT INTO song (title, artist, start_time, play_duration, genre_id, release_year, is_solo, use_yn, youtube_video_id, is_youtube_valid, is_popular, created_at)
SELECT 'Love is Blind', '코드 쿤스트', 0, 199, g.id, 2026, 1, 'Y', 'WcWrqxbjMSg', 1, 1, NOW() FROM genre g WHERE g.code = 'RNB'
  AND NOT EXISTS (SELECT 1 FROM song s WHERE s.artist = '코드 쿤스트' AND s.title = 'Love is Blind');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, 'Love is Blind', 1, NOW() FROM song s WHERE s.artist = '코드 쿤스트' AND s.title = 'Love is Blind'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = 'Love is Blind');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '러브이즈블라인드', 0, NOW() FROM song s WHERE s.artist = '코드 쿤스트' AND s.title = 'Love is Blind'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '러브이즈블라인드');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '러브 이즈 블라인드', 0, NOW() FROM song s WHERE s.artist = '코드 쿤스트' AND s.title = 'Love is Blind'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '러브 이즈 블라인드');
-- 2026.07.22 최고 12위
INSERT INTO song (title, artist, start_time, play_duration, genre_id, release_year, is_solo, use_yn, youtube_video_id, is_youtube_valid, is_popular, created_at)
SELECT '여름아 부탁해', '볼빨간사춘기', 0, 230, g.id, 2026, 1, 'Y', '93c8W1EDgWo', 1, 1, NOW() FROM genre g WHERE g.code = 'INDIE'
  AND NOT EXISTS (SELECT 1 FROM song s WHERE s.artist = '볼빨간사춘기' AND s.title = '여름아 부탁해');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '여름아 부탁해', 1, NOW() FROM song s WHERE s.artist = '볼빨간사춘기' AND s.title = '여름아 부탁해'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '여름아 부탁해');
-- 2026.05.11 최고 13위
INSERT INTO song (title, artist, start_time, play_duration, genre_id, release_year, is_solo, use_yn, youtube_video_id, is_youtube_valid, is_popular, created_at)
SELECT 'Heavy Serenade', 'NMIXX', 0, 180, g.id, 2026, 0, 'Y', 'WPNxfUe16MI', 1, 1, NOW() FROM genre g WHERE g.code = 'IDOL'
  AND NOT EXISTS (SELECT 1 FROM song s WHERE s.artist = 'NMIXX' AND s.title = 'Heavy Serenade');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, 'Heavy Serenade', 1, NOW() FROM song s WHERE s.artist = 'NMIXX' AND s.title = 'Heavy Serenade'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = 'Heavy Serenade');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '헤비세레나데', 0, NOW() FROM song s WHERE s.artist = 'NMIXX' AND s.title = 'Heavy Serenade'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '헤비세레나데');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '헤비 세레나데', 0, NOW() FROM song s WHERE s.artist = 'NMIXX' AND s.title = 'Heavy Serenade'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '헤비 세레나데');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '헤비세레네이드', 0, NOW() FROM song s WHERE s.artist = 'NMIXX' AND s.title = 'Heavy Serenade'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '헤비세레네이드');
-- 2026.08.31 최고 14위
INSERT INTO song (title, artist, start_time, play_duration, genre_id, release_year, is_solo, use_yn, youtube_video_id, is_youtube_valid, is_popular, created_at)
SELECT '노스탈지아', '빅나티', 0, 195, g.id, 2026, 1, 'Y', 'lCev6efEaY8', 1, 1, NOW() FROM genre g WHERE g.code = 'HIPHOP'
  AND NOT EXISTS (SELECT 1 FROM song s WHERE s.artist = '빅나티' AND s.title = '노스탈지아');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '노스탈지아', 1, NOW() FROM song s WHERE s.artist = '빅나티' AND s.title = '노스탈지아'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '노스탈지아');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, 'nostalgia', 0, NOW() FROM song s WHERE s.artist = '빅나티' AND s.title = '노스탈지아'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = 'nostalgia');
-- 2026.03.06 최고 17위
INSERT INTO song (title, artist, start_time, play_duration, genre_id, release_year, is_solo, use_yn, youtube_video_id, is_youtube_valid, is_popular, created_at)
SELECT 'TICK TOCK', '김하온', 0, 230, g.id, 2026, 1, 'Y', 'Nx9pNz6-Wns', 1, 1, NOW() FROM genre g WHERE g.code = 'HIPHOP'
  AND NOT EXISTS (SELECT 1 FROM song s WHERE s.artist = '김하온' AND s.title = 'TICK TOCK');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, 'TICK TOCK', 1, NOW() FROM song s WHERE s.artist = '김하온' AND s.title = 'TICK TOCK'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = 'TICK TOCK');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '틱톡', 0, NOW() FROM song s WHERE s.artist = '김하온' AND s.title = 'TICK TOCK'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '틱톡');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '틱 톡', 0, NOW() FROM song s WHERE s.artist = '김하온' AND s.title = 'TICK TOCK'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '틱 톡');
-- 2026.05.13 최고 17위
INSERT INTO song (title, artist, start_time, play_duration, genre_id, release_year, is_solo, use_yn, youtube_video_id, is_youtube_valid, is_popular, created_at)
SELECT '외사랑', '진영', 0, 197, g.id, 2026, 1, 'Y', 'K8LuRUBPJ3Q', 1, 1, NOW() FROM genre g WHERE g.code = 'BALLAD'
  AND NOT EXISTS (SELECT 1 FROM song s WHERE s.artist = '진영' AND s.title = '외사랑');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '외사랑', 1, NOW() FROM song s WHERE s.artist = '진영' AND s.title = '외사랑'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '외사랑');
-- 2026.10.21 최고 24위
INSERT INTO song (title, artist, start_time, play_duration, genre_id, release_year, is_solo, use_yn, youtube_video_id, is_youtube_valid, is_popular, created_at)
SELECT '삐그덕', '크러쉬', 0, 181, g.id, 2026, 1, 'Y', 'P9uWE81TXao', 1, 1, NOW() FROM genre g WHERE g.code = 'RNB'
  AND NOT EXISTS (SELECT 1 FROM song s WHERE s.artist = '크러쉬' AND s.title = '삐그덕');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '삐그덕', 1, NOW() FROM song s WHERE s.artist = '크러쉬' AND s.title = '삐그덕'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '삐그덕');
-- 2026.09.10 최고 26위
INSERT INTO song (title, artist, start_time, play_duration, genre_id, release_year, is_solo, use_yn, youtube_video_id, is_youtube_valid, is_popular, created_at)
SELECT 'Dear my crazy soulmate', '아이유', 0, 156, g.id, 2026, 1, 'Y', 'VBQLwezHbf8', 1, 1, NOW() FROM genre g WHERE g.code = 'RNB'
  AND NOT EXISTS (SELECT 1 FROM song s WHERE s.artist = '아이유' AND s.title = 'Dear my crazy soulmate');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, 'Dear my crazy soulmate', 1, NOW() FROM song s WHERE s.artist = '아이유' AND s.title = 'Dear my crazy soulmate'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = 'Dear my crazy soulmate');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '디어마이크레이지소울메이트', 0, NOW() FROM song s WHERE s.artist = '아이유' AND s.title = 'Dear my crazy soulmate'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '디어마이크레이지소울메이트');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '디어 마이 크레이지 소울메이트', 0, NOW() FROM song s WHERE s.artist = '아이유' AND s.title = 'Dear my crazy soulmate'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '디어 마이 크레이지 소울메이트');
-- 2026.09.10 최고 28위
INSERT INTO song (title, artist, start_time, play_duration, genre_id, release_year, is_solo, use_yn, youtube_video_id, is_youtube_valid, is_popular, created_at)
SELECT '이 별로부터', '아이유', 0, 225, g.id, 2026, 1, 'Y', '3kUy0NtkBZw', 1, 1, NOW() FROM genre g WHERE g.code = 'BALLAD'
  AND NOT EXISTS (SELECT 1 FROM song s WHERE s.artist = '아이유' AND s.title = '이 별로부터');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '이 별로부터', 1, NOW() FROM song s WHERE s.artist = '아이유' AND s.title = '이 별로부터'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '이 별로부터');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '이별로부터', 0, NOW() FROM song s WHERE s.artist = '아이유' AND s.title = '이 별로부터'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '이별로부터');
-- 2026.08.31 최고 29위
INSERT INTO song (title, artist, start_time, play_duration, genre_id, release_year, is_solo, use_yn, youtube_video_id, is_youtube_valid, is_popular, created_at)
SELECT 'Skibidi', '소녀시대-효리수', 0, 167, g.id, 2026, 0, 'Y', 'x7VpgR0qv2I', 1, 1, NOW() FROM genre g WHERE g.code = 'IDOL'
  AND NOT EXISTS (SELECT 1 FROM song s WHERE s.artist = '소녀시대-효리수' AND s.title = 'Skibidi');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, 'Skibidi', 1, NOW() FROM song s WHERE s.artist = '소녀시대-효리수' AND s.title = 'Skibidi'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = 'Skibidi');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '스키비디', 0, NOW() FROM song s WHERE s.artist = '소녀시대-효리수' AND s.title = 'Skibidi'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '스키비디');
-- 2026.09.28 최고 35위
INSERT INTO song (title, artist, start_time, play_duration, genre_id, release_year, is_solo, use_yn, youtube_video_id, is_youtube_valid, is_popular, created_at)
SELECT 'CRASH', '올데이프로젝트', 0, 173, g.id, 2026, 0, 'Y', 'GJbGY8gMkL0', 1, 1, NOW() FROM genre g WHERE g.code = 'IDOL'
  AND NOT EXISTS (SELECT 1 FROM song s WHERE s.artist = '올데이프로젝트' AND s.title = 'CRASH');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, 'CRASH', 1, NOW() FROM song s WHERE s.artist = '올데이프로젝트' AND s.title = 'CRASH'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = 'CRASH');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '크래쉬', 0, NOW() FROM song s WHERE s.artist = '올데이프로젝트' AND s.title = 'CRASH'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '크래쉬');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '크래시', 0, NOW() FROM song s WHERE s.artist = '올데이프로젝트' AND s.title = 'CRASH'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '크래시');
-- 2026.02.27 최고 42위
INSERT INTO song (title, artist, start_time, play_duration, genre_id, release_year, is_solo, use_yn, youtube_video_id, is_youtube_valid, is_popular, created_at)
SELECT 'GO', 'BLACKPINK', 0, 196, g.id, 2026, 0, 'Y', 'YlMStV8OYLQ', 1, 1, NOW() FROM genre g WHERE g.code = 'IDOL'
  AND NOT EXISTS (SELECT 1 FROM song s WHERE s.artist = 'BLACKPINK' AND s.title = 'GO');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, 'GO', 1, NOW() FROM song s WHERE s.artist = 'BLACKPINK' AND s.title = 'GO'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = 'GO');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '고', 0, NOW() FROM song s WHERE s.artist = 'BLACKPINK' AND s.title = 'GO'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '고');
-- 2026.05.22 최고 42위
INSERT INTO song (title, artist, start_time, play_duration, genre_id, release_year, is_solo, use_yn, youtube_video_id, is_youtube_valid, is_popular, created_at)
SELECT 'BOOMPALA', '르세라핌', 0, 176, g.id, 2026, 0, 'Y', 'AatDwQmB52M', 1, 1, NOW() FROM genre g WHERE g.code = 'IDOL'
  AND NOT EXISTS (SELECT 1 FROM song s WHERE s.artist = '르세라핌' AND s.title = 'BOOMPALA');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, 'BOOMPALA', 1, NOW() FROM song s WHERE s.artist = '르세라핌' AND s.title = 'BOOMPALA'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = 'BOOMPALA');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '붐팔라', 0, NOW() FROM song s WHERE s.artist = '르세라핌' AND s.title = 'BOOMPALA'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '붐팔라');
-- 2026.07.24 최고 45위
INSERT INTO song (title, artist, start_time, play_duration, genre_id, release_year, is_solo, use_yn, youtube_video_id, is_youtube_valid, is_popular, created_at)
SELECT 'Less than a Lover', '제니', 0, 146, g.id, 2026, 1, 'Y', 'po587BaQIyw', 1, 1, NOW() FROM genre g WHERE g.code = 'IDOL'
  AND NOT EXISTS (SELECT 1 FROM song s WHERE s.artist = '제니' AND s.title = 'Less than a Lover');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, 'Less than a Lover', 1, NOW() FROM song s WHERE s.artist = '제니' AND s.title = 'Less than a Lover'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = 'Less than a Lover');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '레스댄어러버', 0, NOW() FROM song s WHERE s.artist = '제니' AND s.title = 'Less than a Lover'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '레스댄어러버');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '레스 댄 어 러버', 0, NOW() FROM song s WHERE s.artist = '제니' AND s.title = 'Less than a Lover'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '레스 댄 어 러버');
-- 2026.02.25 최고 53위
INSERT INTO song (title, artist, start_time, play_duration, genre_id, release_year, is_solo, use_yn, youtube_video_id, is_youtube_valid, is_popular, created_at)
SELECT '눈을 감아도', '순순희', 0, 258, g.id, 2026, 0, 'Y', '9LLPiBlyWlw', 1, 0, NOW() FROM genre g WHERE g.code = 'BALLAD'
  AND NOT EXISTS (SELECT 1 FROM song s WHERE s.artist = '순순희' AND s.title = '눈을 감아도');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '눈을 감아도', 1, NOW() FROM song s WHERE s.artist = '순순희' AND s.title = '눈을 감아도'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '눈을 감아도');
-- 2026.04.26 최고 99위
INSERT INTO song (title, artist, start_time, play_duration, genre_id, release_year, is_solo, use_yn, youtube_video_id, is_youtube_valid, is_popular, created_at)
SELECT '떠나가요, 떠나지마요', '순순희', 0, 271, g.id, 2026, 0, 'Y', '5jJHSlcimt8', 1, 0, NOW() FROM genre g WHERE g.code = 'BALLAD'
  AND NOT EXISTS (SELECT 1 FROM song s WHERE s.artist = '순순희' AND s.title = '떠나가요, 떠나지마요');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '떠나가요, 떠나지마요', 1, NOW() FROM song s WHERE s.artist = '순순희' AND s.title = '떠나가요, 떠나지마요'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '떠나가요, 떠나지마요');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '떠나가요 떠나지마요', 0, NOW() FROM song s WHERE s.artist = '순순희' AND s.title = '떠나가요, 떠나지마요'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '떠나가요 떠나지마요');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '시대를 초월한 마음', 0, NOW() FROM song s WHERE s.artist = '순순희' AND s.title = '떠나가요, 떠나지마요'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '시대를 초월한 마음');
-- 2026.08.03 최고 53위
INSERT INTO song (title, artist, start_time, play_duration, genre_id, release_year, is_solo, use_yn, youtube_video_id, is_youtube_valid, is_popular, created_at)
SELECT 'Surfin'' Boy', '레드벨벳', 0, 169, g.id, 2026, 0, 'Y', '_jNthplQeYI', 1, 0, NOW() FROM genre g WHERE g.code = 'IDOL'
  AND NOT EXISTS (SELECT 1 FROM song s WHERE s.artist = '레드벨벳' AND s.title = 'Surfin'' Boy');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, 'Surfin'' Boy', 1, NOW() FROM song s WHERE s.artist = '레드벨벳' AND s.title = 'Surfin'' Boy'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = 'Surfin'' Boy');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '서핑보이', 0, NOW() FROM song s WHERE s.artist = '레드벨벳' AND s.title = 'Surfin'' Boy'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '서핑보이');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '서핀보이', 0, NOW() FROM song s WHERE s.artist = '레드벨벳' AND s.title = 'Surfin'' Boy'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '서핀보이');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '서핑 보이', 0, NOW() FROM song s WHERE s.artist = '레드벨벳' AND s.title = 'Surfin'' Boy'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '서핑 보이');
-- 2026.02.11 최고 61위
INSERT INTO song (title, artist, start_time, play_duration, genre_id, release_year, is_solo, use_yn, youtube_video_id, is_youtube_valid, is_popular, created_at)
SELECT '끝사랑', '테이', 0, 256, g.id, 2026, 1, 'Y', 'HUBMveYNVQY', 1, 0, NOW() FROM genre g WHERE g.code = 'BALLAD'
  AND NOT EXISTS (SELECT 1 FROM song s WHERE s.artist = '테이' AND s.title = '끝사랑');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '끝사랑', 1, NOW() FROM song s WHERE s.artist = '테이' AND s.title = '끝사랑'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '끝사랑');
-- 2026.03.20 최고 61위
INSERT INTO song (title, artist, start_time, play_duration, genre_id, release_year, is_solo, use_yn, youtube_video_id, is_youtube_valid, is_popular, created_at)
SELECT 'KISS KISS KISS', '나우아임영', 0, 219, g.id, 2026, 1, 'Y', 'GaXHx2LITsI', 1, 0, NOW() FROM genre g WHERE g.code = 'HIPHOP'
  AND NOT EXISTS (SELECT 1 FROM song s WHERE s.artist = '나우아임영' AND s.title = 'KISS KISS KISS');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, 'KISS KISS KISS', 1, NOW() FROM song s WHERE s.artist = '나우아임영' AND s.title = 'KISS KISS KISS'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = 'KISS KISS KISS');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '키스키스키스', 0, NOW() FROM song s WHERE s.artist = '나우아임영' AND s.title = 'KISS KISS KISS'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '키스키스키스');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '키스 키스 키스', 0, NOW() FROM song s WHERE s.artist = '나우아임영' AND s.title = 'KISS KISS KISS'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '키스 키스 키스');
-- 2026.01.16 최고 63위
INSERT INTO song (title, artist, start_time, play_duration, genre_id, release_year, is_solo, use_yn, youtube_video_id, is_youtube_valid, is_popular, created_at)
SELECT '사랑의 언어', '김민석', 0, 186, g.id, 2026, 1, 'Y', 'iia7-963KDM', 1, 0, NOW() FROM genre g WHERE g.code = 'OST'
  AND NOT EXISTS (SELECT 1 FROM song s WHERE s.artist = '김민석' AND s.title = '사랑의 언어');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '사랑의 언어', 1, NOW() FROM song s WHERE s.artist = '김민석' AND s.title = '사랑의 언어'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '사랑의 언어');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, 'Love Language', 0, NOW() FROM song s WHERE s.artist = '김민석' AND s.title = '사랑의 언어'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = 'Love Language');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '러브랭귀지', 0, NOW() FROM song s WHERE s.artist = '김민석' AND s.title = '사랑의 언어'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '러브랭귀지');
-- 2026.01.16 최고 89위
INSERT INTO song (title, artist, start_time, play_duration, genre_id, release_year, is_solo, use_yn, youtube_video_id, is_youtube_valid, is_popular, created_at)
SELECT 'Daydream', '웬디', 0, 273, g.id, 2026, 1, 'Y', 'UKY1AaJfFWM', 1, 0, NOW() FROM genre g WHERE g.code = 'OST'
  AND NOT EXISTS (SELECT 1 FROM song s WHERE s.artist = '웬디' AND s.title = 'Daydream');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, 'Daydream', 1, NOW() FROM song s WHERE s.artist = '웬디' AND s.title = 'Daydream'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = 'Daydream');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '데이드림', 0, NOW() FROM song s WHERE s.artist = '웬디' AND s.title = 'Daydream'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '데이드림');
-- 2026.07.21 최고 64위
INSERT INTO song (title, artist, start_time, play_duration, genre_id, release_year, is_solo, use_yn, youtube_video_id, is_youtube_valid, is_popular, created_at)
SELECT 'Vitamin ME', '프로미스나인', 0, 191, g.id, 2026, 0, 'Y', '0QpnRwsp71A', 1, 0, NOW() FROM genre g WHERE g.code = 'IDOL'
  AND NOT EXISTS (SELECT 1 FROM song s WHERE s.artist = '프로미스나인' AND s.title = 'Vitamin ME');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, 'Vitamin ME', 1, NOW() FROM song s WHERE s.artist = '프로미스나인' AND s.title = 'Vitamin ME'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = 'Vitamin ME');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '비타민미', 0, NOW() FROM song s WHERE s.artist = '프로미스나인' AND s.title = 'Vitamin ME'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '비타민미');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '비타민 미', 0, NOW() FROM song s WHERE s.artist = '프로미스나인' AND s.title = 'Vitamin ME'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '비타민 미');
-- 2026.09.08 최고 75위
INSERT INTO song (title, artist, start_time, play_duration, genre_id, release_year, is_solo, use_yn, youtube_video_id, is_youtube_valid, is_popular, created_at)
SELECT 'Guitarist', '도경수', 0, 164, g.id, 2026, 1, 'Y', 'YO7WN9Q6M_E', 1, 0, NOW() FROM genre g WHERE g.code = 'BALLAD'
  AND NOT EXISTS (SELECT 1 FROM song s WHERE s.artist = '도경수' AND s.title = 'Guitarist');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, 'Guitarist', 1, NOW() FROM song s WHERE s.artist = '도경수' AND s.title = 'Guitarist'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = 'Guitarist');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '기타리스트', 0, NOW() FROM song s WHERE s.artist = '도경수' AND s.title = 'Guitarist'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '기타리스트');
-- 2026.04.20 최고 78위
INSERT INTO song (title, artist, start_time, play_duration, genre_id, release_year, is_solo, use_yn, youtube_video_id, is_youtube_valid, is_popular, created_at)
SELECT 'Ode to Love', 'NCT WISH', 0, 192, g.id, 2026, 0, 'Y', 'YRvRDhADyI4', 1, 0, NOW() FROM genre g WHERE g.code = 'IDOL'
  AND NOT EXISTS (SELECT 1 FROM song s WHERE s.artist = 'NCT WISH' AND s.title = 'Ode to Love');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, 'Ode to Love', 1, NOW() FROM song s WHERE s.artist = 'NCT WISH' AND s.title = 'Ode to Love'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = 'Ode to Love');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '오드투러브', 0, NOW() FROM song s WHERE s.artist = 'NCT WISH' AND s.title = 'Ode to Love'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '오드투러브');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '오드 투 러브', 0, NOW() FROM song s WHERE s.artist = 'NCT WISH' AND s.title = 'Ode to Love'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '오드 투 러브');
-- 2026.10.12 최고 93위
INSERT INTO song (title, artist, start_time, play_duration, genre_id, release_year, is_solo, use_yn, youtube_video_id, is_youtube_valid, is_popular, created_at)
SELECT 'I SPY', 'NCT WISH', 0, 186, g.id, 2026, 0, 'Y', 'YKPo7k1-rdI', 1, 0, NOW() FROM genre g WHERE g.code = 'IDOL'
  AND NOT EXISTS (SELECT 1 FROM song s WHERE s.artist = 'NCT WISH' AND s.title = 'I SPY');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, 'I SPY', 1, NOW() FROM song s WHERE s.artist = 'NCT WISH' AND s.title = 'I SPY'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = 'I SPY');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '아이스파이', 0, NOW() FROM song s WHERE s.artist = 'NCT WISH' AND s.title = 'I SPY'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '아이스파이');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '아이 스파이', 0, NOW() FROM song s WHERE s.artist = 'NCT WISH' AND s.title = 'I SPY'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '아이 스파이');
-- 2026.06.08 최고 80위
INSERT INTO song (title, artist, start_time, play_duration, genre_id, release_year, is_solo, use_yn, youtube_video_id, is_youtube_valid, is_popular, created_at)
SELECT 'VIRAL', '보이넥스트도어', 0, 199, g.id, 2026, 0, 'Y', 'Phfxz5mdhuU', 1, 0, NOW() FROM genre g WHERE g.code = 'IDOL'
  AND NOT EXISTS (SELECT 1 FROM song s WHERE s.artist = '보이넥스트도어' AND s.title = 'VIRAL');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, 'VIRAL', 1, NOW() FROM song s WHERE s.artist = '보이넥스트도어' AND s.title = 'VIRAL'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = 'VIRAL');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '바이럴', 0, NOW() FROM song s WHERE s.artist = '보이넥스트도어' AND s.title = 'VIRAL'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '바이럴');
-- 2026.05.11 최고 94위
INSERT INTO song (title, artist, start_time, play_duration, genre_id, release_year, is_solo, use_yn, youtube_video_id, is_youtube_valid, is_popular, created_at)
SELECT '똑똑똑', '보이넥스트도어', 0, 156, g.id, 2026, 0, 'Y', 'hyHEoDgLtsg', 1, 0, NOW() FROM genre g WHERE g.code = 'IDOL'
  AND NOT EXISTS (SELECT 1 FROM song s WHERE s.artist = '보이넥스트도어' AND s.title = '똑똑똑');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '똑똑똑', 1, NOW() FROM song s WHERE s.artist = '보이넥스트도어' AND s.title = '똑똑똑'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '똑똑똑');
-- 2026.04.13 최고 86위
INSERT INTO song (title, artist, start_time, play_duration, genre_id, release_year, is_solo, use_yn, youtube_video_id, is_youtube_valid, is_popular, created_at)
SELECT '하루에 하루만 더', '투모로우바이투게더', 0, 154, g.id, 2026, 0, 'Y', 'gNoOJj3_sOE', 1, 0, NOW() FROM genre g WHERE g.code = 'IDOL'
  AND NOT EXISTS (SELECT 1 FROM song s WHERE s.artist = '투모로우바이투게더' AND s.title = '하루에 하루만 더');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '하루에 하루만 더', 1, NOW() FROM song s WHERE s.artist = '투모로우바이투게더' AND s.title = '하루에 하루만 더'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '하루에 하루만 더');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, 'Stick With You', 0, NOW() FROM song s WHERE s.artist = '투모로우바이투게더' AND s.title = '하루에 하루만 더'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = 'Stick With You');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '스틱위드유', 0, NOW() FROM song s WHERE s.artist = '투모로우바이투게더' AND s.title = '하루에 하루만 더'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '스틱위드유');
-- 2026.11.16 최고 97위
INSERT INTO song (title, artist, start_time, play_duration, genre_id, release_year, is_solo, use_yn, youtube_video_id, is_youtube_valid, is_popular, created_at)
SELECT 'Angel Bite', '투모로우바이투게더', 0, 154, g.id, 2026, 0, 'Y', 'nKwNI5HNA18', 1, 0, NOW() FROM genre g WHERE g.code = 'IDOL'
  AND NOT EXISTS (SELECT 1 FROM song s WHERE s.artist = '투모로우바이투게더' AND s.title = 'Angel Bite');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, 'Angel Bite', 1, NOW() FROM song s WHERE s.artist = '투모로우바이투게더' AND s.title = 'Angel Bite'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = 'Angel Bite');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '엔젤바이트', 0, NOW() FROM song s WHERE s.artist = '투모로우바이투게더' AND s.title = 'Angel Bite'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '엔젤바이트');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '엔젤 바이트', 0, NOW() FROM song s WHERE s.artist = '투모로우바이투게더' AND s.title = 'Angel Bite'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '엔젤 바이트');
-- 2026.05.18 최고 89위
INSERT INTO song (title, artist, start_time, play_duration, genre_id, release_year, is_solo, use_yn, youtube_video_id, is_youtube_valid, is_popular, created_at)
SELECT 'LIVE FAST DIE SLOW', '태양', 0, 181, g.id, 2026, 1, 'Y', 'UKYhKAdJyWQ', 1, 0, NOW() FROM genre g WHERE g.code = 'IDOL'
  AND NOT EXISTS (SELECT 1 FROM song s WHERE s.artist = '태양' AND s.title = 'LIVE FAST DIE SLOW');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, 'LIVE FAST DIE SLOW', 1, NOW() FROM song s WHERE s.artist = '태양' AND s.title = 'LIVE FAST DIE SLOW'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = 'LIVE FAST DIE SLOW');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '리브패스트다이슬로우', 0, NOW() FROM song s WHERE s.artist = '태양' AND s.title = 'LIVE FAST DIE SLOW'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '리브패스트다이슬로우');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '리브 패스트 다이 슬로우', 0, NOW() FROM song s WHERE s.artist = '태양' AND s.title = 'LIVE FAST DIE SLOW'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '리브 패스트 다이 슬로우');
-- 2026.06.15 최고 92위
INSERT INTO song (title, artist, start_time, play_duration, genre_id, release_year, is_solo, use_yn, youtube_video_id, is_youtube_valid, is_popular, created_at)
SELECT 'Do your dance', '라이즈', 0, 177, g.id, 2026, 0, 'Y', 'of1LhNo-fps', 1, 0, NOW() FROM genre g WHERE g.code = 'IDOL'
  AND NOT EXISTS (SELECT 1 FROM song s WHERE s.artist = '라이즈' AND s.title = 'Do your dance');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, 'Do your dance', 1, NOW() FROM song s WHERE s.artist = '라이즈' AND s.title = 'Do your dance'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = 'Do your dance');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '두유어댄스', 0, NOW() FROM song s WHERE s.artist = '라이즈' AND s.title = 'Do your dance'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '두유어댄스');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '두 유어 댄스', 0, NOW() FROM song s WHERE s.artist = '라이즈' AND s.title = 'Do your dance'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '두 유어 댄스');
-- 2026.10.12 최고 92위
INSERT INTO song (title, artist, start_time, play_duration, genre_id, release_year, is_solo, use_yn, youtube_video_id, is_youtube_valid, is_popular, created_at)
SELECT 'Star Trace', '플레이브', 0, 179, g.id, 2026, 0, 'Y', 'uxpe8wF2iMw', 1, 0, NOW() FROM genre g WHERE g.code = 'IDOL'
  AND NOT EXISTS (SELECT 1 FROM song s WHERE s.artist = '플레이브' AND s.title = 'Star Trace');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, 'Star Trace', 1, NOW() FROM song s WHERE s.artist = '플레이브' AND s.title = 'Star Trace'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = 'Star Trace');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '스타트레이스', 0, NOW() FROM song s WHERE s.artist = '플레이브' AND s.title = 'Star Trace'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '스타트레이스');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '스타 트레이스', 0, NOW() FROM song s WHERE s.artist = '플레이브' AND s.title = 'Star Trace'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '스타 트레이스');
-- 2026.03.06 최고 94위
INSERT INTO song (title, artist, start_time, play_duration, genre_id, release_year, is_solo, use_yn, youtube_video_id, is_youtube_valid, is_popular, created_at)
SELECT '싹', 'OXYNOVA', 0, 271, g.id, 2026, 0, 'Y', 'QQUOL5vca6s', 1, 0, NOW() FROM genre g WHERE g.code = 'HIPHOP'
  AND NOT EXISTS (SELECT 1 FROM song s WHERE s.artist = 'OXYNOVA' AND s.title = '싹');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '싹', 1, NOW() FROM song s WHERE s.artist = 'OXYNOVA' AND s.title = '싹'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '싹');
-- 2026.07.27 최고 97위
INSERT INTO song (title, artist, start_time, play_duration, genre_id, release_year, is_solo, use_yn, youtube_video_id, is_youtube_valid, is_popular, created_at)
SELECT 'Shut The Door', 'Young K', 0, 172, g.id, 2026, 1, 'Y', 'zLLVVYtSN_Q', 1, 0, NOW() FROM genre g WHERE g.code = 'BAND'
  AND NOT EXISTS (SELECT 1 FROM song s WHERE s.artist = 'Young K' AND s.title = 'Shut The Door');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, 'Shut The Door', 1, NOW() FROM song s WHERE s.artist = 'Young K' AND s.title = 'Shut The Door'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = 'Shut The Door');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '셧더도어', 0, NOW() FROM song s WHERE s.artist = 'Young K' AND s.title = 'Shut The Door'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '셧더도어');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '셧 더 도어', 0, NOW() FROM song s WHERE s.artist = 'Young K' AND s.title = 'Shut The Door'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '셧 더 도어');
-- 2026.09.08 최고 99위
INSERT INTO song (title, artist, start_time, play_duration, genre_id, release_year, is_solo, use_yn, youtube_video_id, is_youtube_valid, is_popular, created_at)
SELECT '또또', '임영웅', 0, 189, g.id, 2026, 1, 'Y', 'wX2APcQRrZk', 1, 0, NOW() FROM genre g WHERE g.code = 'TROT'
  AND NOT EXISTS (SELECT 1 FROM song s WHERE s.artist = '임영웅' AND s.title = '또또');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '또또', 1, NOW() FROM song s WHERE s.artist = '임영웅' AND s.title = '또또'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '또또');
-- 2026.05.20 최고 100위
INSERT INTO song (title, artist, start_time, play_duration, genre_id, release_year, is_solo, use_yn, youtube_video_id, is_youtube_valid, is_popular, created_at)
SELECT 'Smile Boy', '로이킴', 0, 186, g.id, 2026, 1, 'Y', 'SmBmBYF46ZU', 1, 0, NOW() FROM genre g WHERE g.code = 'BALLAD'
  AND NOT EXISTS (SELECT 1 FROM song s WHERE s.artist = '로이킴' AND s.title = 'Smile Boy');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, 'Smile Boy', 1, NOW() FROM song s WHERE s.artist = '로이킴' AND s.title = 'Smile Boy'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = 'Smile Boy');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '스마일보이', 0, NOW() FROM song s WHERE s.artist = '로이킴' AND s.title = 'Smile Boy'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '스마일보이');
INSERT INTO song_answer (song_id, answer, is_primary, created_at) SELECT s.id, '스마일 보이', 0, NOW() FROM song s WHERE s.artist = '로이킴' AND s.title = 'Smile Boy'
  AND NOT EXISTS (SELECT 1 FROM song_answer x WHERE x.song_id = s.id AND x.answer = '스마일 보이');

COMMIT;
