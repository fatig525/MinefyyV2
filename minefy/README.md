# 7Sins Music (Fabric 1.21.11, Java 21) - project id: minefy

Tahap yang sudah ada: UI Liquid Glass, navigation (MENU/MUSIC/SPEC/SETTINGS), Music Player lokal, Fullscreen Search,
Dynamic Island, SPEC monitor, Settings tersimpan. Spotify dan YouTube Music menyusul setelah build ini lolos.

- Musik: MP3 dan WAV (MP4/M4A menyusul) di `config/minefy/music/` (subfolder = playlist). Nama file `Artist - Judul.mp3`.
- Lirik: otomatis dari lrclib.net lalu disimpan sebagai .lrc.
- Tombol: M buka menu, N kursor Dynamic Island, Esc tutup/kembali. Bisa diganti di Options > Controls > 7Sins Music.
- Build: upload isi folder ini ke GitHub, jalankan workflow `build` (Gradle 9.2.0).
