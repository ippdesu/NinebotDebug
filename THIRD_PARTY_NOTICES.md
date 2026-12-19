# Third-Party Notices

## AndroidX and Material Components

This project uses AndroidX and Material Components for Android under the
Apache License 2.0.

## Ninebot names and firmware

Ninebot, Segway-Ninebot, Mz MIX and related product names are trademarks of
their respective owners. This repository is not an official Ninebot project.

The repository includes only the firmware packages referenced by the built-in
recommended-firmware buttons. Experimental boot-animation packages, extracted
commercial assets and unrelated firmware are not included. Users remain
responsible for obtaining and using any additional firmware only where they
have the necessary rights and authorization.

The `F90M_DIS_v2_5_11_speed.bin` image was supplied by the user as a third-party
F90M / older FZMix speed firmware package. No matching stock DIS image was
provided. The app labels it as a third-party upload and does not offer a stock
restore image for that profile.

## Protocol implementation

The Bluetooth and firmware container implementations are provided for
interoperability research and maintenance of the user's own equipment. Review
the source before redistributing it or using it with a different vehicle model.

## Custom F90M Fork Notice

This custom branch (`ippdesu/NinebotDebug`, branch `feat/f90m-v5-suite`) is an
unofficial derivative work based on `EVWD1337/NinebotDebug`
(`Copyright (c) 2026 ReaWork`), licensed under the MIT License (see `LICENSE`).
The application package ID (`com.reawork.tftpatcher.f90m`), display name, and
launcher icon have been changed to distinguish this custom build from the
upstream project.

In addition to the upstream `F90M_DIS_v2_5_11_speed.bin` and
`F90M_DIS_v2_5_11_stock.bin` packages, this branch bundles
`F90M_DIS_v2_5_11_speed_v5_4.bin` (a community-derived V5.4 firmware patch
supporting parameterized Nitro current, ESS braking hazard lights, and
display-cap lock combo). Flashing custom firmware is solely at the user's own
risk.
