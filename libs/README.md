# libs/

Place **`libmpv-2.dll`** here before building or running Chalchitra from source.

## Source & Version (v2.0.0)

v2.0.0 bundles **`mpv-dev-lgpl-x86_64-v3-20261216-git-9880c3f7a5.7z`** from:
- LGPL builds: **https://github.com/zhongfly/mpv-winbuild/releases**
- Upstream Windows CMake toolchain: **https://github.com/shinchiro/mpv-winbuild-cmake/releases**

Extract `libmpv-2.dll` (and optionally `include/` + `libmpv.dll.a`) into `libs/`.

## Verifying it works

```powershell
python -c "import os, ctypes; os.environ['PATH'] = r'libs' + os.pathsep + os.environ['PATH']; ctypes.CDLL('libs/libmpv-2.dll'); print('OK')"
```

## Licensing

- **Chalchitra**: GNU General Public License v3.0
- **`libmpv-2.dll`**: LGPL v2.1+ (compatible with GPL v3.0)
