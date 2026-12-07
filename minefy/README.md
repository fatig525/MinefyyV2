# 7Sins Music (Fabric 1.21.11, Java 21) - project id: minefy

Halaman: MENU, MUSIC, LYRICS, STYLE, SPEC, SETTINGS (+ fullscreen Search dari MUSIC).
- Musik lokal: MP3 dan WAV di `config/minefy/music/` (subfolder = playlist). Cover diambil dari tag ID3.
- Spotify (Windows 10/11, tanpa Premium): mod mengikuti aplikasi Spotify desktop lewat sesi media Windows. Play/pause/next/prev/seek dan volume dua arah. Audio tetap dari Spotify.
- Lirik: LRCLIB dan NetEase (word-by-word bila tersedia), disimpan di `config/minefy/lyrics`.
- Tombol: M buka menu, N kursor Dynamic Island, Esc tutup/kembali.
- Build: upload isi folder ini ke GitHub, jalankan workflow `build` (Gradle 9.2.0).
