# 7Sins Music (Fabric 1.21.11, Java 21) - project id: minefy

Halaman: MENU, MUSIC, LYRICS, STYLE, SPEC, SETTINGS (+ fullscreen Search dari MUSIC).
- Lagu lokal: MP3 dan WAV di `config/minefy/music/`. Spotify: Windows 10/11, tanpa Premium, mengikuti aplikasi Spotify desktop.
- Lirik: LRCLIB dan NetEase. Mode lirik: Floating (sisi kiri/kanan layar) dan Sky (di langit, mengikuti arah pandang).
- Font TTF + cover HD: butuh build dengan `-PuseTextures=true` (lihat .github/workflows/build.yml). Font diunduh otomatis oleh Gradle
  dari github.com/google/fonts (lisensi SIL OFL). Bila build tekstur gagal, workflow otomatis jatuh ke mode aman.
- Tombol: M buka menu, N kursor Dynamic Island, Esc tutup/kembali.
