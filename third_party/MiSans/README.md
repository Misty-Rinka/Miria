# MiSans Font License & Attribution

- **Fonts**: MiSans © Xiaomi Corporation
- **Official Site**: https://hyperos.mi.com/font/
- **Download Page**: https://hyperos.mi.com/font/en/download/
- **License Agreement**: [MiSans-License-Agreement.pdf](./MiSans-License-Agreement.pdf) (official copy from https://hyperos.mi.com/font-download/MiSans%E5%AD%97%E4%BD%93%E7%9F%A5%E8%AF%86%E4%BA%A7%E6%9D%83%E8%AE%B8%E5%8F%AF%E5%8D%8F%E8%AE%AE.pdf)

## Compliance Notes

- MiSans is free for commercial and non-commercial use when embedded in apps.
- Per the MiSans License Agreement, Miria does **not** commit or redistribute standalone font binaries in this repository, and does **not** modify, subset, or convert the official font files.
- Instead, the Gradle task `downloadMiSansFonts` downloads the official `MiSans.zip` package directly from `hyperos.mi.com`, verifies its SHA-256 checksum, and extracts the unmodified static `.ttf` files into the gitignored `app/src/main/res/font/` directory at build time.
- In-app attribution ("Fonts: MiSans © Xiaomi") and license details are displayed under **Display → About & Licenses**.
