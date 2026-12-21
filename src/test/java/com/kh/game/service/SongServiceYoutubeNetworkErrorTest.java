package com.kh.game.service;

import com.kh.game.dto.GameSettings;
import com.kh.game.entity.Genre;
import com.kh.game.entity.Song;
import com.kh.game.repository.SongRepository;
import com.kh.game.service.YouTubeValidationService.ValidationResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * 서버가 YouTube 에 연결하지 못할 때 게임 출제.
 * 영상은 사용자 브라우저가 재생하므로, 서버가 확인하지 못했다고 곡을 빼면 모든 게임이 시작되지 않는다.
 */
class SongServiceYoutubeNetworkErrorTest {

    private final SongRepository songRepository = mock(SongRepository.class);
    private final YouTubeValidationService validationService = mock(YouTubeValidationService.class);
    private final SongService songService =
            new SongService(songRepository, null, null, null, null, validationService);

    @BeforeEach
    void setUp() {
        Genre genre = new Genre();
        genre.setId(32L);
        Song song = new Song();
        song.setId(1L);
        song.setTitle("제목");
        song.setArtist("가수");
        song.setReleaseYear(2026);
        song.setGenre(genre);
        song.setYoutubeVideoId("videoId");
        when(songRepository.findPopularSongsForGame(any(), any())).thenReturn(List.of(song));
        when(songRepository.findByUseYnAndHasAudioSourceExcludingGenre(any(), any())).thenReturn(List.of(song));
        when(songRepository.findPopularRetroSongsForGame(any())).thenReturn(List.of(song));
    }

    @Test
    @DisplayName("확인하지 못한 곡은 모든 출제 경로에서 그대로 나온다")
    void undeterminedSongIsPlayable() {
        when(validationService.validateVideo(anyString()))
                .thenReturn(ValidationResult.undetermined("네트워크 오류: null", "네트워크 오류: null"));

        assertSelectable(1);
    }

    @Test
    @DisplayName("삭제가 확인된 곡은 모든 출제 경로에서 빠진다")
    void rejectedSongIsExcluded() {
        when(validationService.validateVideo(anyString()))
                .thenReturn(ValidationResult.invalid("HTTP 404", "HTTP 404"));

        assertSelectable(0);
    }

    private void assertSelectable(int expected) {
        GameSettings settings = new GameSettings();
        assertThat(songService.getRandomSongsWithValidation(1, settings).getSongs()).hasSize(expected);
        assertThat(songService.getRandomRetroSongsWithValidation(1, settings).getSongs()).hasSize(expected);
        assertThat(songService.getAllValidatedSongsByArtist("가수")).hasSize(expected);
        assertThat(count(songService.getValidatedRandomSongExcluding(null, Set.of()))).isEqualTo(expected);
        assertThat(count(songService.getValidatedRandomSongWithSettings(settings, Set.of()))).isEqualTo(expected);
        assertThat(count(songService.getValidatedSongByGenre(32L, List.of()).getSong())).isEqualTo(expected);
        assertThat(count(songService.getValidatedSongByArtist("가수", List.of()).getSong())).isEqualTo(expected);
        assertThat(count(songService.getValidatedSongByYear(2026, List.of()).getSong())).isEqualTo(expected);
    }

    private int count(Song song) {
        return song == null ? 0 : 1;
    }
}
