# installer/

Inno Setup 7 script and wizard image generator for **Chalchitra v2.1.0**.

## Build Steps

```powershell
# 1. Build unpacked PyInstaller bundle into dist/Chalchitra
.\venv\Scripts\pyinstaller.exe --clean --noconfirm Chalchitra.spec

# 2. Generate high-contrast Lemon-Green wizard BMPs
.\venv\Scripts\python.exe installer/make_wizard_images.py

# 3. Compile Windows Setup executable into dist/Chalchitra-Setup-2.1.0.exe
& "$env:LOCALAPPDATA\Programs\Inno Setup 7\ISCC.exe" installer\Chalchitra.iss
```
