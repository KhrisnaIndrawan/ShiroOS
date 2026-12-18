# ShiroOS dan CarLink Shiro

ShiroOS adalah fork StradaOS 2.53.0 untuk head unit Shiro. Package launcher adalah
`com.shiroos.launcher`, komponen Home `com.shiroos.launcher/com.stradaos.launcher.Main`.
OpenLauncher (`local.shiro.openlauncher`) tetap bisa dipakai dan menyimpan pengaturannya sendiri.

## Sebelum mengganti Home

1. Saat kendaraan parkir, ekspor konfigurasi OpenLauncher melalui Backup & Restore. Simpan file untuk kembali ke OpenLauncher. ShiroOS tidak mengimpor format tersebut.
2. Pastikan CarLink Shiro (`com.carlink.shiro`) bisa dibuka dan tersambung dengan ponsel. Pertahankan pengaturan hotspot, Bluetooth, USB dan audio yang sudah bekerja.
3. Instal APK ShiroOS sebagai aplikasi Android biasa. Buka dari daftar aplikasi sebelum memilih Home permanen.
4. Ketuk Android Auto dan CarPlay secara bergantian. Keduanya membuka CarLink Shiro. CarLink mengelola pemilihan ponsel dan koneksi. Tekan lama masing-masing tombol untuk memilih aplikasi lain. Jika Shiro tidak tersedia, launcher memakai mekanisme deteksi StradaOS.
5. Periksa radio, kamera mundur, tombol setir dan Settings. Bila perlu, pilih ulang Radio (`com.hcn.autoradio`), pengaturan unit (`com.hcn.autosetting`), Maps dan YouTube Music.
6. Di Setelan Android → Aplikasi default → Aplikasi Home, pilih ShiroOS. Uji Home dari CarLink, buka lagi sesi yang berjalan, cek audio dan coba siklus ACC mati/nyala. Untuk kembali, pilih OpenLauncher di menu Home yang sama. Pertahankan kedua launcher selama uji.

## Widget musik

Di ShiroOS, buka **Settings → Music → Music from any app**, pilih **ShiroOS** lalu aktifkan **Allow notification access**. Izin ini juga memberi ShiroOS akses ke notifikasi aplikasi lain. Koneksi CarLink tetap bisa dipakai tanpa izin ini.

Putar lagu lewat CarPlay atau Android Auto lalu kembali ke Home. Mulai CarLink Shiro 1.0.27, sinkronisasi informasi lagu Android Auto aktif secara bawaan jika belum ada pilihan tersimpan. Judul, artis, sampul dan waktu putar mengikuti data dari ponsel.

Mulai ShiroOS 2.53.2, menjeda lagu tetap menampilkan judul. Saat CarPlay terputus, widget menampilkan lagu dari pemutar lain yang aktif atau kembali ke **Nothing playing** jika tidak ada data lagu.

## Batas integrasi

- Dashboard tidak menampilkan video proyeksi di dalam peta. Kedua tombol membuka aplikasi yang sama tanpa memaksa mode atau memulai sesi USB tambahan.
- Nama internal dan sebagian teks masih mengikuti StradaOS. Pembaruan Android memerlukan package yang sama dan sertifikat yang cocok.

## Instal dan perbarui

Unduh **ShiroOS-X.Y.Z.apk** dari [rilis stabil terbaru](https://github.com/KhrisnaIndrawan/ShiroOS/releases/latest). File StradaOS-X.Y.Z.apk di rilis yang sama adalah salinan identik untuk kompatibilitas dengan updater ShiroOS 2.53.0. Cukup instal satu APK.

Buka **Settings → About → Check for updates → Download and install**. Jika Android meminta izin instalasi, izinkan untuk ShiroOS, kembali, lalu ulangi pemeriksaan. Konfirmasi pembaruan di installer Android. Jangan hapus instalasi lama.

Mulai 2.53.1, saat kembali ke Home, ShiroOS otomatis memeriksa rilis stabil paling sering sekali setiap enam jam. Pemeriksaan manual tetap tersedia. Unduhan perlu persetujuan. Jika API GitHub tidak dapat diakses, aplikasi membaca aset `update.json` dari rilis stabil terbaru di repo yang sama. APK harus lolos pemeriksaan SHA-256, nama package, versi dan sertifikat. Versi debug tidak menerima pembaruan.

## Preparing the next stable release

1. Increase both `versionCode` and the three-part `versionName` in `app/build.gradle`. Update the notes and both versioned URLs in `update.json`. Run `./gradlew :app:testReleaseUnitTest :app:assembleDebug`.
2. Commit the reviewed source. With JDK 17, Android SDK 35 and Build Tools 35.0.0, run `scripts/shiro-release.sh`. Set `GRADLE_BIN` to use a local Gradle 8.11.1 installation. The signing inputs are `test.p12` and `test.pass` in `$SHIROOS_KEY_DIR` (default `~/.android/shiroos-local`). Keep both private and backed up separately from Git. The signer must match the pinned certificate in Updates.java.
3. Verify the output under `build/shiro/vX.Y.Z/`. Use the matching commit on main for the `vX.Y.Z` release. Publish the ShiroOS APK, its .sha256 file, the identical StradaOS alias and update.json together. Mark it as the latest stable release only after checking the assets.
4. Verify both a fresh download and an in-place update from the previous version. Keep the previous release available. To correct a published build, release a higher version instead of replacing an existing asset.
