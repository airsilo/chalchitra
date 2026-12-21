# src/main.py
import sys
import os
import json
import time
import math
import queue
import random
import ctypes
import hashlib
import locale
import threading

# --- libmpv DLL discovery (before importing mpv) ---
_dll_handles = []
_mpv_dll = None

if getattr(sys, 'frozen', False):
    base_dir = sys._MEIPASS
else:
    base_dir = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))

if os.name == 'nt':
    libmpv_dir = os.path.join(base_dir, 'libs')
    dll_path = os.path.join(libmpv_dir, 'libmpv-2.dll')
    if os.path.isfile(dll_path):
        os.environ["PATH"] = libmpv_dir + os.pathsep + os.environ.get("PATH", "")
        try:
            _dll_handles.append(os.add_dll_directory(libmpv_dir))
        except (AttributeError, OSError):
            pass
        _mpv_dll = ctypes.CDLL(dll_path)
    else:
        print(f"WARNING: {dll_path} not found")

import mpv
from mpv import MpvRenderParam, _mpv_render_context_render
from PySide6.QtWidgets import (
    QApplication, QWidget, QVBoxLayout, QHBoxLayout, QSizeGrip,
    QFileDialog, QPushButton, QSlider, QLabel, QSizePolicy, QStyle,
    QMenu, QDialog, QSpinBox, QDoubleSpinBox, QCheckBox,
    QColorDialog, QDialogButtonBox, QFormLayout, QFontComboBox,
    QListWidget, QListWidgetItem, QComboBox, QLineEdit, QAbstractItemView,
    QMessageBox, QTextEdit
)
from PySide6.QtGui import (
    QAction, QActionGroup, QKeySequence, QShortcut, QFont, QFontDatabase,
    QPixmap, QImage, QPainter, QPainterPath, QPen, QBrush, QLinearGradient,
    QIcon, QColor, QCursor
)
from PySide6.QtCore import (
    Qt, QTimer, QBuffer, QByteArray, QPoint, QSettings, Signal, QSize,
    QPropertyAnimation, QEasingCurve, QRect, QThread, QEvent
)
from PySide6.QtSvg import QSvgRenderer
from PySide6.QtNetwork import QLocalServer, QLocalSocket

locale.setlocale(locale.LC_NUMERIC, 'C')


# ==================================================================
# Constants & Theme (v2.1.0 — AirSilo Dark Base + #7565FF/#00D9E8 Accents)
# ==================================================================

APP_VERSION = "2.1.0"
APP_URL = "https://airsilo.space"
IPC_SERVER_NAME = "Chalchitra_AirSilo_SingleInstance_v2"

BG            = "#101115"
NAV_BG        = "#0C0D12"
SURFACE_LOW   = "#101115"
SURFACE       = "#1A1C22"
SURFACE_HI    = "#20232B"
SURFACE_TOP   = "#252832"
PRIMARY       = "#00D9E8"
PRIMARY_HOVER = "#4CEBFF"
ON_PRIMARY    = "#06171A"
SECONDARY     = "#7565FF"
TERTIARY      = "#9E93FF"
PINK          = "#F472B6"
REC_RED       = "#F43F5E"
ERROR_COLOR   = "#FDA4AF"
WHITE         = "#FFFFFF"
TEXT          = "#F4F5F8"
TEXT_DIM      = "#B0B5C4"
OUTLINE       = "#7E8596"
BORDER        = "#262834"
BORDER_HI     = "#3A3756"

TITLE_H    = 38
CONTROL_H  = 86
PLAYLIST_W = 310

THUMB_W = 176
THUMB_H = 100

RESUME_MIN_DURATION = 60
RESUME_MIN_POS      = 10
RESUME_END_MARGIN   = 10

HDR_MODES    = ('auto', 'on', 'off')
REPEAT_MODES = ('off', 'all', 'one')
ASPECT_PRESETS = [
    ("Auto", "no", True),
    ("16:9", "16:9", True),
    ("4:3", "4:3", True),
    ("21:9", "21:9", True),
    ("16:10", "16:10", True),
    ("1:1", "1:1", True),
    ("Fill (Stretch)", "no", False),
]
MAX_RECENT_FILES = 12

VIDEO_EXTS = {
    '.mp4', '.mkv', '.avi', '.mov', '.webm', '.flv', '.wmv',
    '.m4v', '.ts', '.mpg', '.mpeg', '.m2ts', '.ogv', '.3gp'
}
AUDIO_EXTS = {'.mp3', '.flac', '.wav', '.aac', '.ogg', '.m4a', '.opus', '.wma'}
MEDIA_EXTS = VIDEO_EXTS | AUDIO_EXTS
SUB_EXTS = {'.srt', '.ass', '.ssa', '.vtt', '.sub', '.idx'}

FONT_UI   = "DM Sans"
FONT_DISP = "Bricolage Grotesque"
FONT_MONO = "IBM Plex Mono"


# ==================================================================
# High-Resolution Vector Logo
# ==================================================================

LOGO_SVG = """<svg viewBox="0 0 48 48" fill="none" xmlns="http://www.w3.org/2000/svg">
  <defs>
    <linearGradient id="chalchitra-bg" x1="4" y1="4" x2="44" y2="44" gradientUnits="userSpaceOnUse">
      <stop offset="0" stop-color="#25243C"/>
      <stop offset="1" stop-color="#14151D"/>
    </linearGradient>
    <linearGradient id="chalchitra-grad" x1="16" y1="12" x2="35" y2="36" gradientUnits="userSpaceOnUse">
      <stop offset="0" stop-color="#7565FF"/>
      <stop offset="1" stop-color="#00D9E8"/>
    </linearGradient>
  </defs>
  <rect x="1" y="1" width="46" height="46" rx="11.5" fill="url(#chalchitra-bg)" stroke="#7565FF" stroke-opacity="0.38" stroke-width="1"/>
  <path d="M17.5 14.5C17.5 13 19.2 12.1 20.5 12.9L35 22.4C36.2 23.2 36.2 24.8 35 25.6L20.5 35.1C19.2 35.9 17.5 35 17.5 33.5V14.5Z" fill="url(#chalchitra-grad)"/>
</svg>"""


# ==================================================================
# Paths & Assets
# ==================================================================

ASSETS_DIR = os.path.join(base_dir, 'assets')
FONTS_DIR = os.path.join(ASSETS_DIR, 'fonts')
ICON_PATH = os.path.join(ASSETS_DIR, 'icon.ico')


def app_data_dir() -> str:
    path = os.path.join(
        os.environ.get('LOCALAPPDATA', os.path.expanduser('~')),
        'Chalchitra'
    )
    os.makedirs(path, exist_ok=True)
    return path


def custom_fonts_dir() -> str:
    path = os.path.join(app_data_dir(), 'fonts')
    os.makedirs(path, exist_ok=True)
    return path


def playlists_dir() -> str:
    path = os.path.join(app_data_dir(), 'playlists')
    os.makedirs(path, exist_ok=True)
    return path


def wallpapers_dir() -> str:
    path = os.path.join(app_data_dir(), 'wallpapers')
    os.makedirs(path, exist_ok=True)
    return path


def screenshots_dir() -> str:
    pics = os.path.join(os.path.expanduser('~'), 'Pictures', 'Chalchitra')
    os.makedirs(pics, exist_ok=True)
    return pics


def recordings_dir() -> str:
    vids = os.path.join(os.path.expanduser('~'), 'Videos', 'Chalchitra')
    os.makedirs(vids, exist_ok=True)
    return vids


def load_fonts():
    for folder in (FONTS_DIR, custom_fonts_dir()):
        if os.path.isdir(folder):
            for fn in os.listdir(folder):
                if fn.lower().endswith(('.ttf', '.otf')):
                    QFontDatabase.addApplicationFont(os.path.join(folder, fn))


def font_available(family: str) -> bool:
    return family in QFontDatabase.families()


def pick_font(preferred: str, fallback: str = "Roboto") -> str:
    if font_available(preferred):
        return preferred
    if font_available(fallback):
        return fallback
    return "Segoe UI"


def make_icon_font(size: int = 20) -> QFont:
    f = QFont("Material Symbols Outlined")
    f.setPixelSize(size)
    return f


def make_mono_font(size: int = 11) -> QFont:
    f = QFont(pick_font(FONT_MONO, "Consolas"))
    f.setPixelSize(size)
    return f


# ==================================================================
# Volume curve & settings
# ==================================================================

def slider_to_mpv_volume(slider_val: int) -> float:
    if slider_val <= 0:
        return 0.0
    if slider_val <= 100:
        return 100.0 * (slider_val / 100.0) ** 0.5
    return float(slider_val)


def mpv_to_slider_volume(mpv_val) -> int:
    if mpv_val is None or mpv_val <= 0:
        return 0
    if mpv_val <= 100:
        return int(round(100.0 * (mpv_val / 100.0) ** 2))
    return int(round(mpv_val))


def make_settings() -> QSettings:
    return QSettings(os.path.join(app_data_dir(), 'settings.ini'), QSettings.IniFormat)


DEFAULT_SUB = {
    'font': 'Roboto',
    'size': 55,
    'bold': False,
    'color': '#FFFFFF',
    'outline_color': '#000000',
    'outline_size': 3.0,
}


# ==================================================================
# SVG & Icon Helpers
# ==================================================================

def render_svg_pixmap(svg: str, size: int) -> QPixmap:
    renderer = QSvgRenderer(QByteArray(svg.encode('utf-8')))
    pm = QPixmap(size, size)
    pm.fill(Qt.transparent)
    p = QPainter(pm)
    p.setRenderHint(QPainter.Antialiasing)
    renderer.render(p)
    p.end()
    return pm


def render_svg_image(svg: str, size: int) -> QImage:
    renderer = QSvgRenderer(QByteArray(svg.encode('utf-8')))
    img = QImage(size, size, QImage.Format_ARGB32)
    img.fill(Qt.transparent)
    p = QPainter(img)
    p.setRenderHint(QPainter.Antialiasing)
    renderer.render(p)
    p.end()
    return img


def render_material_icon(name: str, size: int, color: str) -> QPixmap:
    pm = QPixmap(size, size)
    pm.fill(Qt.transparent)
    p = QPainter(pm)
    p.setRenderHint(QPainter.TextAntialiasing)
    f = QFont("Material Symbols Outlined")
    f.setPixelSize(int(size * 0.8))
    p.setFont(f)
    p.setPen(QColor(color))
    p.drawText(pm.rect(), Qt.AlignCenter, name)
    p.end()
    return pm


def ensure_icon():
    if os.path.exists(ICON_PATH):
        return ICON_PATH
    try:
        from PIL import Image
        import io
        os.makedirs(ASSETS_DIR, exist_ok=True)
        sizes = [(16, 16), (24, 24), (32, 32), (48, 48), (64, 64), (128, 128), (256, 256)]
        imgs = []
        for w, _h in sizes:
            img = render_svg_image(LOGO_SVG, w)
            buf = QBuffer()
            buf.open(QBuffer.WriteOnly)
            img.save(buf, "PNG")
            pil = Image.open(io.BytesIO(bytes(buf.data()))).convert("RGBA")
            buf.close()
            imgs.append(pil)
        imgs[-1].save(ICON_PATH, format='ICO', append_images=imgs[:-1], sizes=sizes)
        return ICON_PATH
    except Exception as e:
        print(f"Icon generation skipped: {e}")
        return None


# ==================================================================
# Global Stylesheet
# ==================================================================

STYLESHEET = f"""
#ChalchitraRoot {{ background: {BG}; }}
QWidget {{ color: {TEXT}; font-size: 13px; }}

QPushButton#WinBtn {{
    background: transparent; color: {TEXT_DIM}; border: none; padding: 0;
    border-radius: 6px;
}}
QPushButton#WinBtn:hover {{ background: {SURFACE_HI}; color: {PRIMARY}; }}
QPushButton#WinBtn:pressed {{ background: {SURFACE_TOP}; }}

QPushButton#CloseBtn {{
    background: transparent; color: {TEXT_DIM}; border: none; padding: 0;
    border-radius: 6px;
}}
QPushButton#CloseBtn:hover {{ background: {ERROR_COLOR}; color: #4C0519; }}
QPushButton#CloseBtn:pressed {{ background: {REC_RED}; color: {WHITE}; }}

QMenu {{
    background: {SURFACE}; color: {TEXT};
    border: 1px solid {BORDER_HI}; border-radius: 10px; padding: 5px;
}}
QMenu::item {{
    padding: 7px 24px 7px 12px; min-width: 210px; border-radius: 6px;
}}
QMenu::item:selected {{ background: {PRIMARY}; color: {ON_PRIMARY}; font-weight: 600; }}
QMenu::item:disabled {{ color: {OUTLINE}; }}
QMenu::separator {{ height: 1px; background: {BORDER}; margin: 4px 8px; }}

QPushButton#PlayerBtn {{
    background: transparent; color: {TEXT_DIM}; border: none;
    border-radius: 17px; padding: 0;
}}
QPushButton#PlayerBtn:hover {{ background: {SURFACE_HI}; color: {PRIMARY}; }}
QPushButton#PlayerBtn:pressed {{ background: {SURFACE_TOP}; color: {WHITE}; }}
QPushButton#PlayerBtn:disabled {{ color: {BORDER_HI}; background: transparent; }}

QPushButton#PlayPrimaryBtn {{
    background: transparent; color: {PRIMARY}; border: none;
    border-radius: 18px; padding: 0;
}}
QPushButton#PlayPrimaryBtn:hover {{ background: {SURFACE_HI}; color: {PRIMARY_HOVER}; }}
QPushButton#PlayPrimaryBtn:pressed {{ background: {SURFACE_TOP}; color: {WHITE}; }}
QPushButton#PlayPrimaryBtn:disabled {{ color: {BORDER_HI}; background: transparent; }}

QPushButton#PillBtn {{
    background: {SURFACE_HI}; color: {TEXT_DIM};
    border: 1px solid {BORDER}; border-radius: 13px;
    padding: 0 8px; font-size: 11px; font-weight: 600;
}}
QPushButton#PillBtn:hover {{ border-color: {PRIMARY}; color: {PRIMARY}; background: {SURFACE_TOP}; }}
QPushButton#PillBtn:pressed {{ background: {SURFACE}; }}
QPushButton#PillBtn:disabled {{ color: {OUTLINE}; border-color: {BORDER}; background: {NAV_BG}; }}

QSlider#seekSlider::groove:horizontal {{
    height: 4px; background: {SURFACE_TOP}; border-radius: 2px;
}}
QSlider#seekSlider::sub-page:horizontal {{
    background: qlineargradient(x1:0, y1:0, x2:1, y2:0, stop:0 {PRIMARY}, stop:1 {SECONDARY});
    border-radius: 2px;
}}
QSlider#seekSlider::add-page:horizontal {{
    background: {SURFACE_TOP}; border-radius: 2px;
}}
QSlider#seekSlider::handle:horizontal {{
    background: {PRIMARY}; border: 2px solid {BG};
    width: 12px; height: 12px;
    margin: -5px 0; border-radius: 7px;
}}
QSlider#seekSlider::handle:horizontal:hover {{
    background: {WHITE}; border-color: {PRIMARY};
    width: 14px; height: 14px; margin: -6px 0; border-radius: 8px;
}}

QSlider#volumeSlider::groove:horizontal {{
    height: 3px; background: {SURFACE_TOP}; border-radius: 1px;
}}
QSlider#volumeSlider::sub-page:horizontal {{
    background: {PRIMARY}; border-radius: 1px;
}}
QSlider#volumeSlider::add-page:horizontal {{
    background: {SURFACE_TOP}; border-radius: 1px;
}}
QSlider#volumeSlider::handle:horizontal {{
    background: {TEXT}; width: 10px; height: 10px;
    margin: -4px 0; border-radius: 5px;
}}
QSlider#volumeSlider::handle:horizontal:hover {{ background: {PRIMARY}; }}

#TimeLabel {{ color: {TEXT_DIM}; font-size: 11px; }}
#VolLabel {{ color: {OUTLINE}; font-size: 11px; }}

QDialog {{ background: {BG}; color: {TEXT}; }}
QDialog QLabel {{ color: {TEXT_DIM}; }}
QDialog QLineEdit, QDialog QComboBox, QDialog QSpinBox, QDialog QDoubleSpinBox {{
    background: {SURFACE_HI}; color: {TEXT};
    border: 1px solid {BORDER_HI}; border-radius: 8px;
    padding: 6px 10px; min-height: 22px;
}}
QDialog QLineEdit:focus, QDialog QComboBox:hover, QDialog QSpinBox:hover, QDialog QDoubleSpinBox:hover {{
    border-color: {PRIMARY};
}}
QDialog QComboBox::drop-down {{ border: none; width: 22px; }}
QDialog QComboBox QAbstractItemView {{
    background: {SURFACE}; color: {TEXT};
    selection-background-color: {PRIMARY}; selection-color: {ON_PRIMARY};
    border: 1px solid {BORDER_HI};
}}

QDialog QSpinBox::up-button, QDialog QDoubleSpinBox::up-button {{
    subcontrol-origin: border; subcontrol-position: top right;
    width: 24px; height: 15px;
    background: {SURFACE_TOP}; border-left: 1px solid {BORDER_HI};
    border-top-right-radius: 8px;
}}
QDialog QSpinBox::down-button, QDialog QDoubleSpinBox::down-button {{
    subcontrol-origin: border; subcontrol-position: bottom right;
    width: 24px; height: 15px;
    background: {SURFACE_TOP}; border-left: 1px solid {BORDER_HI};
    border-bottom-right-radius: 8px;
}}
QDialog QSpinBox::up-button:hover, QDialog QDoubleSpinBox::up-button:hover,
QDialog QSpinBox::down-button:hover, QDialog QDoubleSpinBox::down-button:hover {{
    background: {PRIMARY};
}}
QDialog QSpinBox::up-arrow, QDialog QDoubleSpinBox::up-arrow {{
    image: url("data:image/svg+xml;utf8,<svg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 8 8'><path d='M4 1 L7 6 L1 6 Z' fill='%23E8E2F0'/></svg>");
    width: 8px; height: 8px;
}}
QDialog QSpinBox::down-arrow, QDialog QDoubleSpinBox::down-arrow {{
    image: url("data:image/svg+xml;utf8,<svg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 8 8'><path d='M4 7 L1 2 L7 2 Z' fill='%23E8E2F0'/></svg>");
    width: 8px; height: 8px;
}}

QDialog QCheckBox {{ color: {TEXT_DIM}; }}
QDialog QCheckBox::indicator {{
    width: 16px; height: 16px;
    border: 1px solid {BORDER_HI}; border-radius: 4px;
    background: {SURFACE_HI};
}}
QDialog QCheckBox::indicator:checked {{
    background: {PRIMARY}; border-color: {PRIMARY};
}}
QDialog QPushButton {{
    background: {SURFACE_HI}; color: {TEXT};
    border: 1px solid {BORDER_HI}; border-radius: 8px;
    padding: 6px 16px; min-width: 72px; font-weight: 600;
}}
QDialog QPushButton:hover {{ border-color: {PRIMARY}; color: {PRIMARY}; background: {SURFACE_TOP}; }}
QDialog QPushButton:pressed {{ background: {SURFACE}; }}
QDialog QListWidget {{
    background: {SURFACE_LOW}; color: {TEXT};
    border: 1px solid {BORDER}; border-radius: 8px; padding: 4px;
}}
QDialog QListWidget::item {{ padding: 6px 8px; border-radius: 6px; }}
QDialog QListWidget::item:selected {{ background: {SURFACE_TOP}; color: {PRIMARY}; }}
QTextEdit {{
    background: {SURFACE_LOW}; color: {TEXT};
    border: 1px solid {BORDER}; border-radius: 10px; padding: 10px;
}}
"""


# ==================================================================
# Helpers
# ==================================================================

def format_time(seconds) -> str:
    if seconds is None or seconds < 0:
        seconds = 0
    s = int(seconds)
    h, s = divmod(s, 3600)
    m, s = divmod(s, 60)
    return f"{h}:{m:02d}:{s:02d}" if h > 0 else f"{m}:{s:02d}"


def format_speed(s: float) -> str:
    return f"{int(s)}×" if s == int(s) else f"{s:g}×"


def format_delay(d) -> str:
    if d is None:
        d = 0.0
    return f"{d:+.2f}s" if abs(d) > 0.001 else "0.00s"


def format_bytes(n: int) -> str:
    if not n or n <= 0:
        return "0 B"
    for unit in ("B", "KB", "MB", "GB", "TB"):
        if n < 1024 or unit == "TB":
            return f"{n:.2f} {unit}" if unit != "B" else f"{n} B"
        n /= 1024.0
    return f"{n:.2f} TB"


def is_media_file(path: str) -> bool:
    return os.path.isfile(path) and os.path.splitext(path)[1].lower() in MEDIA_EXTS


def is_video_file(path: str) -> bool:
    return os.path.isfile(path) and os.path.splitext(path)[1].lower() in VIDEO_EXTS


def is_subtitle_file(path: str) -> bool:
    return os.path.isfile(path) and os.path.splitext(path)[1].lower() in SUB_EXTS


def scan_media_folder(folder: str) -> list:
    if not os.path.isdir(folder):
        return []
    found = []
    for name in sorted(os.listdir(folder), key=str.lower):
        full = os.path.join(folder, name)
        if is_media_file(full):
            found.append(full)
    return found


def expand_dropped_paths(paths: list) -> tuple[list, list]:
    media, subs = [], []
    for p in paths:
        if os.path.isdir(p):
            media.extend(scan_media_folder(p))
        elif is_subtitle_file(p):
            subs.append(p)
        elif is_media_file(p):
            media.append(p)
    return media, subs


def safe_slug(name: str) -> str:
    cleaned = "".join(c if c.isalnum() or c in ('-', '_') else '_' for c in name.strip().lower())
    while '__' in cleaned:
        cleaned = cleaned.replace('__', '_')
    return cleaned.strip('_') or 'playlist'


# ==================================================================
# Background Timeline Thumbnail Worker (libmpv SW Render API)
# ==================================================================

class ThumbnailWorker(QThread):
    thumbnail_ready = Signal(str, int, QImage)

    def __init__(self, parent=None):
        super().__init__(parent)
        self._lock = threading.Lock()
        self._wake = threading.Event()
        self._stop_flag = False
        self._wanted_path = None
        self._wanted_sec = None
        self._loaded_path = None

    def set_media(self, path: str | None):
        with self._lock:
            self._wanted_path = path
            self._wanted_sec = None
        self._wake.set()

    def request_frame(self, path: str, sec: int):
        with self._lock:
            self._wanted_path = path
            self._wanted_sec = max(0, int(sec))
        self._wake.set()

    def stop(self):
        with self._lock:
            self._stop_flag = True
        self._wake.set()
        self.wait(1500)

    def _render_sw(self, ctx) -> QImage | None:
        sz = (ctypes.c_int * 2)(THUMB_W, THUMB_H)
        fmt = ctypes.create_string_buffer(b'bgr0')
        stride = ctypes.c_size_t(THUMB_W * 4)
        buf = ctypes.create_string_buffer(THUMB_W * THUMB_H * 4)
        params = (MpvRenderParam * 5)(
            MpvRenderParam.__new__(MpvRenderParam),
            MpvRenderParam.__new__(MpvRenderParam),
            MpvRenderParam.__new__(MpvRenderParam),
            MpvRenderParam.__new__(MpvRenderParam),
            MpvRenderParam('invalid', None),
        )
        params[0].type_id, params[0].data = 17, ctypes.cast(ctypes.pointer(sz), ctypes.c_void_p)
        params[1].type_id, params[1].data = 18, ctypes.cast(fmt, ctypes.c_void_p)
        params[2].type_id, params[2].data = 19, ctypes.cast(ctypes.pointer(stride), ctypes.c_void_p)
        params[3].type_id, params[3].data = 20, ctypes.cast(buf, ctypes.c_void_p)
        _mpv_render_context_render(ctx._handle, params)
        return QImage(buf.raw, THUMB_W, THUMB_H, THUMB_W * 4, QImage.Format_RGB32).copy()

    def run(self):
        player = None
        ctx = None
        try:
            player = mpv.MPV(
                vo='libmpv', ao='null', hwdec='no',
                aid='no', sid='no', pause=True, quiet=True,
                keep_open='yes', hr_seek='no', sws_scaler='fast-bilinear',
            )
            ctx = mpv.MpvRenderContext(player, 'sw')
        except Exception as e:
            print(f"Thumbnail worker disabled: {e}")
            if player:
                try:
                    player.terminate()
                except Exception:
                    pass
            return

        while True:
            self._wake.wait(0.25)
            self._wake.clear()
            with self._lock:
                if self._stop_flag:
                    break
                target_path = self._wanted_path
                target_sec = self._wanted_sec

            if not target_path or not is_video_file(target_path):
                if self._loaded_path:
                    try:
                        player.stop()
                    except Exception:
                        pass
                    self._loaded_path = None
                continue

            if target_sec is None:
                continue

            try:
                if self._loaded_path != target_path:
                    player.play(target_path)
                    t0 = time.time()
                    while (player.duration or 0) <= 0 and (time.time() - t0) < 1.5:
                        with self._lock:
                            if self._stop_flag or self._wanted_path != target_path:
                                break
                        time.sleep(0.03)
                    self._loaded_path = target_path

                # Re-read latest requested second to skip stale scrubs
                with self._lock:
                    if self._stop_flag or self._wanted_path != target_path:
                        continue
                    target_sec = self._wanted_sec
                if target_sec is None:
                    continue

                player.pause = True
                player.seek(float(target_sec), 'absolute', 'keyframes')
                time.sleep(0.04)

                # If user already moved further, yield quickly
                with self._lock:
                    if self._wanted_sec != target_sec and self._wanted_sec is not None:
                        continue

                img = self._render_sw(ctx)
                if img is not None and not img.isNull():
                    self.thumbnail_ready.emit(target_path, int(target_sec), img)
            except Exception:
                pass

        try:
            if ctx is not None:
                ctx.free()
        except Exception:
            pass
        try:
            if player is not None:
                player.terminate()
        except Exception:
            pass


# ==================================================================
# Translucent Floating Corner OSD Pill
# ==================================================================

class OsdOverlay(QWidget):
    def __init__(self, parent=None):
        super().__init__(parent)
        self.setWindowFlags(
            Qt.Tool | Qt.FramelessWindowHint | Qt.WindowTransparentForInput
        )
        self.setAttribute(Qt.WA_TranslucentBackground)
        self.setAttribute(Qt.WA_ShowWithoutActivating)
        self.setAttribute(Qt.WA_TransparentForMouseEvents)

        self._icon = ""
        self._text = ""

        h = QHBoxLayout(self)
        h.setContentsMargins(14, 8, 16, 8)
        h.setSpacing(8)

        self.icon_lbl = QLabel()
        self.icon_lbl.setFont(make_icon_font(18))
        self.icon_lbl.setStyleSheet(f"color: {PRIMARY}; background: transparent;")
        h.addWidget(self.icon_lbl)

        self.text_lbl = QLabel()
        self.text_lbl.setFont(QFont(pick_font(FONT_UI, "Roboto"), 11, QFont.DemiBold))
        self.text_lbl.setStyleSheet(f"color: {TEXT}; background: transparent;")
        h.addWidget(self.text_lbl)

        self._hide_timer = QTimer(self)
        self._hide_timer.setSingleShot(True)
        self._hide_timer.timeout.connect(self.hide)

    def paintEvent(self, event):
        p = QPainter(self)
        p.setRenderHint(QPainter.Antialiasing)
        r = self.rect().adjusted(1, 1, -1, -1)
        p.setBrush(QBrush(QColor(6, 5, 9, 232)))
        p.setPen(QPen(QColor(61, 54, 80, 220), 1))
        p.drawRoundedRect(r, r.height() / 2.0, r.height() / 2.0)
        p.end()

    def show_message(self, icon_name: str, text: str, duration_ms: int = 1600):
        self.icon_lbl.setText(icon_name)
        self.icon_lbl.setVisible(bool(icon_name))
        self.text_lbl.setText(text)
        self.adjustSize()
        self.reposition()
        self.show()
        self.raise_()
        self._hide_timer.start(duration_ms)

    def reposition(self):
        parent = self.parentWidget()
        if not parent or not hasattr(parent, 'video_container'):
            return
        vc_top_left = parent.video_container.mapToGlobal(QPoint(0, 0))
        min_top_y = parent.mapToGlobal(QPoint(0, TITLE_H)).y()
        x = vc_top_left.x() + 20
        y = max(vc_top_left.y(), min_top_y) + 22
        self.move(x, y)


# ==================================================================
# Timeline Scrub Thumbnail & Chapter Popup
# ==================================================================

class TimelinePreviewPopup(QWidget):
    def __init__(self, parent=None):
        super().__init__(parent)
        self.setWindowFlags(
            Qt.Tool | Qt.FramelessWindowHint | Qt.WindowTransparentForInput
        )
        self.setAttribute(Qt.WA_TranslucentBackground)
        self.setAttribute(Qt.WA_ShowWithoutActivating)
        self.setAttribute(Qt.WA_TransparentForMouseEvents)

        v = QVBoxLayout(self)
        v.setContentsMargins(8, 8, 8, 8)
        v.setSpacing(6)

        self.thumb_lbl = QLabel()
        self.thumb_lbl.setFixedSize(THUMB_W, THUMB_H)
        self.thumb_lbl.setAlignment(Qt.AlignCenter)
        self.thumb_lbl.setStyleSheet(
            f"background: {BG}; border: 1px solid {BORDER}; border-radius: 6px; color: {OUTLINE};"
        )
        v.addWidget(self.thumb_lbl)

        self.time_lbl = QLabel("0:00")
        self.time_lbl.setAlignment(Qt.AlignCenter)
        self.time_lbl.setFont(make_mono_font(12))
        self.time_lbl.setStyleSheet(f"color: {PRIMARY}; font-weight: 700; background: transparent;")
        v.addWidget(self.time_lbl)

        self.chap_lbl = QLabel("")
        self.chap_lbl.setAlignment(Qt.AlignCenter)
        self.chap_lbl.setWordWrap(True)
        self.chap_lbl.setMaximumWidth(THUMB_W)
        self.chap_lbl.setStyleSheet(f"color: {TEXT_DIM}; font-size: 11px; background: transparent;")
        v.addWidget(self.chap_lbl)

    def paintEvent(self, event):
        p = QPainter(self)
        p.setRenderHint(QPainter.Antialiasing)
        r = self.rect().adjusted(1, 1, -1, -1)
        p.setBrush(QBrush(QColor(18, 16, 26, 242)))
        p.setPen(QPen(QColor(BORDER_HI), 1))
        p.drawRoundedRect(r, 10, 10)
        p.end()

    def update_preview(self, time_text: str, chapter_title: str, pixmap: QPixmap | None, is_video: bool):
        self.time_lbl.setText(time_text)
        if chapter_title:
            self.chap_lbl.setText(chapter_title)
            self.chap_lbl.show()
        else:
            self.chap_lbl.hide()

        if is_video:
            self.thumb_lbl.show()
            if pixmap is not None and not pixmap.isNull():
                self.thumb_lbl.setPixmap(
                    pixmap.scaled(THUMB_W, THUMB_H, Qt.KeepAspectRatio, Qt.SmoothTransformation)
                )
            else:
                self.thumb_lbl.setPixmap(QPixmap())
                self.thumb_lbl.setText("Loading preview…")
        else:
            self.thumb_lbl.hide()
        self.adjustSize()


# ==================================================================
# Interactive SeekSlider (with Chapter Ticks & Thumbnail Scrub)
# ==================================================================

class ClickableLabel(QLabel):
    clicked = Signal()

    def mousePressEvent(self, event):
        if event.button() == Qt.LeftButton:
            self.clicked.emit()
            event.accept()
        else:
            super().mousePressEvent(event)


class SeekSlider(QSlider):
    hover_scrub = Signal(float, QPoint)
    hover_left = Signal()

    def __init__(self, orientation, duration_fn, parent=None):
        super().__init__(orientation, parent)
        self._duration_fn = duration_fn
        self._chapters = []
        self.setMouseTracking(True)
        self.setCursor(Qt.PointingHandCursor)

    def set_chapters(self, chapters: list):
        self._chapters = list(chapters or [])
        self.update()

    def chapter_at(self, sec: float) -> str:
        active = ""
        for ch in self._chapters:
            if float(ch.get('time', 0)) <= sec + 0.25:
                active = (ch.get('title') or '').strip()
            else:
                break
        return active

    def _value_at_x(self, x: float) -> int:
        val = QStyle.sliderValueFromPosition(
            self.minimum(), self.maximum(), int(x), max(1, self.width())
        )
        return max(self.minimum(), min(self.maximum(), val))

    def paintEvent(self, event):
        super().paintEvent(event)
        dur = self._duration_fn()
        if not dur or dur <= 0 or not self._chapters:
            return
        p = QPainter(self)
        p.setRenderHint(QPainter.Antialiasing)
        cy = self.height() // 2
        w = max(1, self.width() - 12)
        for ch in self._chapters:
            t = float(ch.get('time', 0))
            if t <= 0 or t >= dur:
                continue
            x = int(6 + (t / dur) * w)
            p.setPen(QPen(QColor(SECONDARY), 2))
            p.drawLine(x, cy - 5, x, cy + 5)
        p.end()

    def mousePressEvent(self, event):
        if event.button() == Qt.LeftButton:
            val = self._value_at_x(event.position().x())
            self.setValue(val)
            self.sliderMoved.emit(val)
        super().mousePressEvent(event)

    def mouseMoveEvent(self, event):
        dur = self._duration_fn()
        if dur and dur > 0:
            frac = self._value_at_x(event.position().x()) / float(max(1, self.maximum()))
            sec = frac * dur
            gpos = self.mapToGlobal(QPoint(int(event.position().x()), 0))
            self.hover_scrub.emit(sec, gpos)
        super().mouseMoveEvent(event)

    def leaveEvent(self, event):
        self.hover_left.emit()
        super().leaveEvent(event)


# ==================================================================
# Video surface
# ==================================================================

class VideoSurface(QWidget):
    double_clicked = Signal()

    def __init__(self, parent=None):
        super().__init__(parent)
        self.setAttribute(Qt.WA_NativeWindow)
        self.setAttribute(Qt.WA_NoSystemBackground, True)
        self.setAutoFillBackground(False)
        self._idle = True

    def set_playing(self, playing: bool):
        self._idle = not playing
        self.update()

    def paintEvent(self, event):
        if not self._idle:
            return
        p = QPainter(self)
        p.fillRect(self.rect(), QColor("#000000"))
        p.end()

    def mouseDoubleClickEvent(self, event):
        if event.button() == Qt.LeftButton:
            self.double_clicked.emit()
            event.accept()
            return
        super().mouseDoubleClickEvent(event)


# ==================================================================
# Welcome overlay
# ==================================================================

class WelcomeOverlay(QWidget):
    import_requested = Signal()
    folder_requested = Signal()
    create_playlist_requested = Signal()
    files_dropped = Signal(list)

    def __init__(self, logo_pixmap, icon_available: bool, parent=None):
        super().__init__(parent)
        self.setObjectName("WelcomeOverlay")
        self.setAcceptDrops(True)
        self.setAttribute(Qt.WA_NativeWindow)
        self._apply_bg(False)

        v = QVBoxLayout(self)
        v.setContentsMargins(28, 24, 28, 24)
        v.setSpacing(0)
        v.addStretch(1)

        if logo_pixmap is not None:
            logo = QLabel()
            logo.setPixmap(logo_pixmap)
            logo.setFixedSize(96, 96)
            logo.setAlignment(Qt.AlignCenter)
            logo.setStyleSheet("background: transparent;")
            v.addWidget(logo, alignment=Qt.AlignHCenter)
            v.addSpacing(18)

        title = QLabel("Chalchitra")
        title.setAlignment(Qt.AlignCenter)
        title.setFont(QFont(pick_font(FONT_DISP, FONT_UI), 28, QFont.ExtraBold))
        title.setStyleSheet(f"color: {TEXT}; letter-spacing: -0.5px; background: transparent;")
        v.addWidget(title)
        v.addSpacing(6)

        self.version_badge = QLabel(f"v{APP_VERSION}  ·  100% OFFLINE  ·  BY AIRSILO")
        self.version_badge.setAlignment(Qt.AlignCenter)
        self.version_badge.setFont(make_mono_font(11))
        self.version_badge.setStyleSheet(
            f"color: {PRIMARY}; background: transparent; border: none; padding: 0;"
        )
        v.addWidget(self.version_badge, alignment=Qt.AlignHCenter)
        v.addSpacing(28)

        btn_row = QHBoxLayout()
        btn_row.setSpacing(10)
        btn_row.setAlignment(Qt.AlignHCenter)

        self.import_btn = QPushButton("Open Media")
        self.import_btn.setCursor(Qt.PointingHandCursor)
        self.import_btn.setFixedHeight(44)
        self.import_btn.setMinimumWidth(165)
        if icon_available:
            self.import_btn.setIcon(QIcon(render_material_icon("play_arrow", 20, ON_PRIMARY)))
            self.import_btn.setIconSize(QSize(20, 20))
        self.import_btn.setStyleSheet(f"""
            QPushButton {{
                background: {PRIMARY}; color: {ON_PRIMARY};
                border: none; border-radius: 22px;
                font-size: 14px; font-weight: 700; padding: 0 24px;
            }}
            QPushButton:hover {{ background: {PRIMARY_HOVER}; }}
            QPushButton:pressed {{ background: #00B7C4; }}
        """)
        self.import_btn.clicked.connect(self.import_requested.emit)
        btn_row.addWidget(self.import_btn)

        self.playlist_btn = QPushButton("Create Playlist")
        self.playlist_btn.setCursor(Qt.PointingHandCursor)
        self.playlist_btn.setFixedHeight(44)
        self.playlist_btn.setMinimumWidth(165)
        if icon_available:
            self.playlist_btn.setIcon(QIcon(render_material_icon("playlist_add", 20, PRIMARY)))
            self.playlist_btn.setIconSize(QSize(20, 20))
        self.playlist_btn.setStyleSheet(f"""
            QPushButton {{
                background: {SURFACE_HI}; color: {TEXT};
                border: 1px solid {BORDER_HI}; border-radius: 22px;
                font-size: 14px; font-weight: 600; padding: 0 22px;
            }}
            QPushButton:hover {{ border-color: {PRIMARY}; color: {PRIMARY}; background: {SURFACE_TOP}; }}
            QPushButton:pressed {{ background: {SURFACE}; }}
        """)
        self.playlist_btn.clicked.connect(self.create_playlist_requested.emit)
        btn_row.addWidget(self.playlist_btn)

        self.folder_btn = QPushButton("Open Folder")
        self.folder_btn.setCursor(Qt.PointingHandCursor)
        self.folder_btn.setFixedHeight(44)
        self.folder_btn.setMinimumWidth(145)
        if icon_available:
            self.folder_btn.setIcon(QIcon(render_material_icon("folder_open", 18, TEXT_DIM)))
            self.folder_btn.setIconSize(QSize(18, 18))
        self.folder_btn.setStyleSheet(f"""
            QPushButton {{
                background: {SURFACE}; color: {TEXT_DIM};
                border: 1px solid {BORDER}; border-radius: 22px;
                font-size: 13px; font-weight: 600; padding: 0 20px;
            }}
            QPushButton:hover {{ border-color: {SECONDARY}; color: {SECONDARY}; background: {SURFACE_HI}; }}
            QPushButton:pressed {{ background: {SURFACE_LOW}; }}
        """)
        self.folder_btn.clicked.connect(self.folder_requested.emit)
        btn_row.addWidget(self.folder_btn)

        v.addLayout(btn_row)
        v.addSpacing(22)

        hint = QLabel("Drag & drop video, audio, folders, or .m3u playlists anywhere")
        hint.setAlignment(Qt.AlignCenter)
        hint.setStyleSheet(f"color: {OUTLINE}; font-size: 12px; background: transparent;")
        v.addWidget(hint)
        v.addStretch(1)

    def _apply_bg(self, hover: bool):
        border_css = f"border: 2px dashed {PRIMARY};" if hover else "border: none;"
        bg = SURFACE if hover else BG
        self.setStyleSheet(f"#WelcomeOverlay {{ background: {bg}; {border_css} }}")

    def dragEnterEvent(self, event):
        if event.mimeData().hasUrls():
            self._apply_bg(True)
            event.acceptProposedAction()

    def dragLeaveEvent(self, event):
        self._apply_bg(False)
        super().dragLeaveEvent(event)

    def dropEvent(self, event):
        self._apply_bg(False)
        paths = [u.toLocalFile() for u in event.mimeData().urls() if u.toLocalFile()]
        if paths:
            self.files_dropped.emit(paths)


# ==================================================================
# Subtitle preview & dialog
# ==================================================================

class SubtitlePreviewWidget(QWidget):
    def __init__(self, parent=None):
        super().__init__(parent)
        self.setMinimumHeight(86)
        self._font = QFont("Roboto", 16)
        self._text_color = QColor("#FFFFFF")
        self._outline_color = QColor("#000000")
        self._outline_size = 3.0

    def configure(self, font: QFont, text_color: QColor, outline_color: QColor, outline_size: float):
        self._font = QFont(font)
        self._font.setPointSize(16)
        self._text_color = QColor(text_color)
        self._outline_color = QColor(outline_color)
        self._outline_size = float(outline_size)
        self.update()

    def paintEvent(self, event):
        p = QPainter(self)
        p.setRenderHint(QPainter.Antialiasing)
        p.setRenderHint(QPainter.TextAntialiasing)

        rect = self.rect().adjusted(1, 1, -1, -1)
        grad = QLinearGradient(0, 0, rect.width(), rect.height())
        grad.setColorAt(0.0, QColor("#20232B"))
        grad.setColorAt(0.5, QColor("#101115"))
        grad.setColorAt(1.0, QColor("#252832"))
        p.setBrush(QBrush(grad))
        p.setPen(QPen(QColor(BORDER_HI), 1))
        p.drawRoundedRect(rect, 8, 8)

        text = "Chalchitra — subtitle preview"
        p.setFont(self._font)
        fm = p.fontMetrics()
        tw = fm.horizontalAdvance(text)
        x = (self.width() - tw) / 2.0
        y = (self.height() + fm.ascent() - fm.descent()) / 2.0

        path = QPainterPath()
        path.addText(x, y, self._font, text)

        if self._outline_size > 0.05:
            pen = QPen(self._outline_color, self._outline_size * 1.4, Qt.SolidLine, Qt.RoundCap, Qt.RoundJoin)
            p.strokePath(path, pen)
        p.fillPath(path, QBrush(self._text_color))
        p.end()


class SubtitleSettingsDialog(QDialog):
    def __init__(self, parent, current: dict):
        super().__init__(parent)
        self.setWindowTitle("Subtitle Settings")
        self.setModal(True)
        self.setMinimumWidth(490)
        self._fonts_changed = False

        self.text_color = QColor(current.get('color', '#FFFFFF'))
        self.outline_color = QColor(current.get('outline_color', '#000000'))

        form = QFormLayout(self)
        form.setLabelAlignment(Qt.AlignRight | Qt.AlignVCenter)
        form.setFormAlignment(Qt.AlignLeft | Qt.AlignTop)
        form.setVerticalSpacing(10)
        form.setContentsMargins(18, 18, 18, 18)

        font_row = QWidget()
        font_row.setStyleSheet("background: transparent;")
        font_row_layout = QHBoxLayout(font_row)
        font_row_layout.setContentsMargins(0, 0, 0, 0)
        font_row_layout.setSpacing(6)

        self.font_combo = QFontComboBox()
        self.font_combo.setCurrentFont(QFont(current.get('font', 'Roboto')))
        font_row_layout.addWidget(self.font_combo, stretch=1)

        self.add_font_btn = QPushButton("Load Font…")
        self.add_font_btn.setToolTip("Load a custom .ttf or .otf font")
        self.add_font_btn.setFixedHeight(32)
        self.add_font_btn.clicked.connect(self._load_custom_font)
        font_row_layout.addWidget(self.add_font_btn)

        form.addRow("Font family", font_row)

        self.size_spin = QSpinBox()
        self.size_spin.setRange(10, 200)
        self.size_spin.setValue(int(current.get('size', 55)))
        form.addRow("Font size", self.size_spin)

        self.bold_check = QCheckBox("Bold")
        self.bold_check.setChecked(bool(current.get('bold', False)))
        form.addRow("", self.bold_check)

        self.text_color_btn = QPushButton()
        self._refresh_color_btn(self.text_color_btn, self.text_color)
        self.text_color_btn.clicked.connect(self._pick_text)
        form.addRow("Text color", self.text_color_btn)

        self.outline_btn = QPushButton()
        self._refresh_color_btn(self.outline_btn, self.outline_color)
        self.outline_btn.clicked.connect(self._pick_outline)
        form.addRow("Outline color", self.outline_btn)

        self.outline_size = QDoubleSpinBox()
        self.outline_size.setRange(0.0, 10.0)
        self.outline_size.setSingleStep(0.5)
        self.outline_size.setValue(float(current.get('outline_size', 3.0)))
        form.addRow("Outline size", self.outline_size)

        self.preview = SubtitlePreviewWidget()
        form.addRow("Preview", self.preview)

        buttons = QDialogButtonBox(
            QDialogButtonBox.StandardButton.Ok | QDialogButtonBox.StandardButton.Cancel
        )
        self.reset_btn = buttons.addButton("Reset to Default", QDialogButtonBox.ButtonRole.ResetRole)
        self.reset_btn.clicked.connect(self._reset_to_default)
        buttons.accepted.connect(self.accept)
        buttons.rejected.connect(self.reject)
        form.addRow(buttons)

        self.font_combo.currentFontChanged.connect(self._update_preview)
        self.size_spin.valueChanged.connect(self._update_preview)
        self.bold_check.toggled.connect(self._update_preview)
        self.outline_size.valueChanged.connect(self._update_preview)

        self._update_preview()

    def _reset_to_default(self):
        self.font_combo.setCurrentFont(QFont(DEFAULT_SUB['font']))
        self.size_spin.setValue(int(DEFAULT_SUB['size']))
        self.bold_check.setChecked(bool(DEFAULT_SUB['bold']))
        self.text_color = QColor(DEFAULT_SUB['color'])
        self._refresh_color_btn(self.text_color_btn, self.text_color)
        self.outline_color = QColor(DEFAULT_SUB['outline_color'])
        self._refresh_color_btn(self.outline_btn, self.outline_color)
        self.outline_size.setValue(float(DEFAULT_SUB['outline_size']))
        self._update_preview()

    def _load_custom_font(self):
        path, _ = QFileDialog.getOpenFileName(
            self, "Load Custom Font", "", "Font Files (*.ttf *.otf);;All Files (*.*)"
        )
        if not path:
            return
        dest = os.path.join(custom_fonts_dir(), os.path.basename(path))
        try:
            import shutil
            if os.path.abspath(path) != os.path.abspath(dest):
                shutil.copy2(path, dest)
        except Exception as e:
            QMessageBox.warning(self, "Font Error", f"Could not copy font:\n{e}")
            return
        fid = QFontDatabase.addApplicationFont(dest)
        if fid == -1:
            QMessageBox.warning(self, "Font Error", "Failed to register selected font.")
            return
        families = QFontDatabase.applicationFontFamilies(fid)
        if families:
            self.font_combo.setCurrentFont(QFont(families[0]))
            self._fonts_changed = True

    def fonts_changed(self) -> bool:
        return self._fonts_changed

    def _refresh_color_btn(self, btn: QPushButton, color: QColor):
        r, g, b, _ = color.getRgb()
        fg = '#000' if (r * 0.299 + g * 0.587 + b * 0.114) > 128 else '#fff'
        btn.setText(color.name().upper())
        btn.setStyleSheet(
            f"background: {color.name()}; color: {fg};"
            f"border: 1px solid {BORDER_HI}; border-radius: 8px;"
            f"padding: 6px 16px; min-height: 22px;"
        )

    def _pick_text(self):
        c = QColorDialog.getColor(self.text_color, self, "Text Color")
        if c.isValid():
            self.text_color = c
            self._refresh_color_btn(self.text_color_btn, c)
            self._update_preview()

    def _pick_outline(self):
        c = QColorDialog.getColor(self.outline_color, self, "Outline Color")
        if c.isValid():
            self.outline_color = c
            self._refresh_color_btn(self.outline_btn, c)
            self._update_preview()

    def _update_preview(self):
        f = self.font_combo.currentFont()
        f.setBold(self.bold_check.isChecked())
        self.preview.configure(f, self.text_color, self.outline_color, self.outline_size.value())

    def get_values(self) -> dict:
        return {
            'font': self.font_combo.currentFont().family(),
            'size': self.size_spin.value(),
            'bold': self.bold_check.isChecked(),
            'color': self.text_color.name(),
            'outline_color': self.outline_color.name(),
            'outline_size': self.outline_size.value(),
        }


# ==================================================================
# Manual Audio Sync Dialog
# ==================================================================

class AudioSyncDialog(QDialog):
    delay_changed = Signal(float)

    def __init__(self, parent, current_delay: float = 0.0):
        super().__init__(parent)
        self.setWindowTitle("Manual Audio Sync")
        self.setModal(False)
        self.setFixedWidth(400)

        v = QVBoxLayout(self)
        v.setContentsMargins(18, 18, 18, 18)
        v.setSpacing(12)

        title = QLabel("Audio / Video Sync Offset")
        title.setFont(QFont(pick_font(FONT_DISP, FONT_UI), 13, QFont.Bold))
        title.setStyleSheet(f"color: {TEXT};")
        v.addWidget(title)

        hint = QLabel("Negative (−) plays audio earlier · Positive (+) delays audio later")
        hint.setWordWrap(True)
        hint.setStyleSheet(f"color: {TEXT_DIM}; font-size: 12px;")
        v.addWidget(hint)

        spin_row = QHBoxLayout()
        spin_row.setSpacing(10)

        lbl = QLabel("Delay (seconds):")
        lbl.setStyleSheet(f"color: {TEXT}; font-weight: 600;")
        spin_row.addWidget(lbl)

        self.spin = QDoubleSpinBox()
        self.spin.setRange(-30.0, 30.0)
        self.spin.setDecimals(2)
        self.spin.setSingleStep(0.05)
        self.spin.setSuffix(" s")
        self.spin.setFont(make_mono_font(13))
        self.spin.setValue(float(current_delay or 0.0))
        self.spin.valueChanged.connect(self._on_spin)
        spin_row.addWidget(self.spin, stretch=1)
        v.addLayout(spin_row)

        nudge_row1 = QHBoxLayout()
        nudge_row1.setSpacing(6)
        for text, delta in [("-1.0s", -1.0), ("-0.5s", -0.5), ("-0.1s", -0.1), ("-0.05s", -0.05)]:
            b = QPushButton(text)
            b.clicked.connect(lambda _=False, d=delta: self.spin.setValue(self.spin.value() + d))
            nudge_row1.addWidget(b)
        v.addLayout(nudge_row1)

        nudge_row2 = QHBoxLayout()
        nudge_row2.setSpacing(6)
        for text, delta in [("+0.05s", 0.05), ("+0.1s", 0.1), ("+0.5s", 0.5), ("+1.0s", 1.0)]:
            b = QPushButton(text)
            b.clicked.connect(lambda _=False, d=delta: self.spin.setValue(self.spin.value() + d))
            nudge_row2.addWidget(b)
        v.addLayout(nudge_row2)

        foot = QHBoxLayout()
        reset_btn = QPushButton("Reset (0.00s)")
        reset_btn.clicked.connect(lambda: self.spin.setValue(0.0))
        foot.addWidget(reset_btn)
        foot.addStretch(1)
        done_btn = QPushButton("Done")
        done_btn.setStyleSheet(
            f"background: {PRIMARY}; color: {ON_PRIMARY}; border: none;"
            f"border-radius: 16px; padding: 6px 20px; font-weight: 700;"
        )
        done_btn.clicked.connect(self.accept)
        foot.addWidget(done_btn)
        v.addLayout(foot)

    def _on_spin(self, val: float):
        self.delay_changed.emit(round(val, 2))

    def set_delay(self, val: float):
        self.spin.blockSignals(True)
        self.spin.setValue(float(val or 0.0))
        self.spin.blockSignals(False)


# ==================================================================
# Media Inspector Dialog
# ==================================================================

class MediaInspectorDialog(QDialog):
    def __init__(self, parent, report_text: str):
        super().__init__(parent)
        self.setWindowTitle("Media Inspector")
        self.setModal(True)
        self.setMinimumSize(540, 440)
        self._report_text = report_text

        v = QVBoxLayout(self)
        v.setContentsMargins(18, 18, 18, 18)
        v.setSpacing(12)

        hdr = QLabel("Media & Stream Inspector")
        hdr.setFont(QFont(pick_font(FONT_DISP, FONT_UI), 14, QFont.Bold))
        hdr.setStyleSheet(f"color: {TEXT};")
        v.addWidget(hdr)

        self.view = QTextEdit()
        self.view.setReadOnly(True)
        self.view.setFont(make_mono_font(12))
        self.view.setPlainText(report_text)
        v.addWidget(self.view, stretch=1)

        foot = QHBoxLayout()
        copy_btn = QPushButton("Copy Info")
        copy_btn.clicked.connect(self._copy)
        foot.addWidget(copy_btn)
        foot.addStretch(1)
        close_btn = QPushButton("Close")
        close_btn.setStyleSheet(
            f"background: {PRIMARY}; color: {ON_PRIMARY}; border: none;"
            f"border-radius: 16px; padding: 6px 20px; font-weight: 700;"
        )
        close_btn.clicked.connect(self.accept)
        foot.addWidget(close_btn)
        v.addLayout(foot)

    def _copy(self):
        cb = QApplication.clipboard()
        if cb:
            cb.setText(self._report_text)


# ==================================================================
# Create Playlist Dialog & Docked Playlist Drawer
# ==================================================================

class CreatePlaylistDialog(QDialog):
    def __init__(self, parent, initial_paths=None, initial_name: str = ""):
        super().__init__(parent)
        self.setWindowTitle("Create Playlist")
        self.setModal(True)
        self.setMinimumSize(520, 460)
        self._paths = list(initial_paths or [])

        v = QVBoxLayout(self)
        v.setContentsMargins(18, 18, 18, 18)
        v.setSpacing(12)

        name_row = QHBoxLayout()
        name_lbl = QLabel("Playlist name:")
        name_lbl.setStyleSheet(f"color: {TEXT}; font-weight: 600;")
        name_row.addWidget(name_lbl)

        self.name_edit = QLineEdit()
        self.name_edit.setPlaceholderText("e.g. Weekend Movies, Anime Watchlist…")
        self.name_edit.setText(initial_name)
        name_row.addWidget(self.name_edit, stretch=1)
        v.addLayout(name_row)

        act_row = QHBoxLayout()
        act_row.setSpacing(6)
        add_files_btn = QPushButton("+ Add Files")
        add_files_btn.clicked.connect(self._add_files)
        act_row.addWidget(add_files_btn)

        add_folder_btn = QPushButton("+ Add Folder")
        add_folder_btn.clicked.connect(self._add_folder)
        act_row.addWidget(add_folder_btn)

        up_btn = QPushButton("Move Up")
        up_btn.clicked.connect(lambda: self._move(-1))
        act_row.addWidget(up_btn)

        down_btn = QPushButton("Move Down")
        down_btn.clicked.connect(lambda: self._move(1))
        act_row.addWidget(down_btn)

        rem_btn = QPushButton("Remove")
        rem_btn.clicked.connect(self._remove_selected)
        act_row.addWidget(rem_btn)
        v.addLayout(act_row)

        self.list_widget = QListWidget()
        self.list_widget.setSelectionMode(QAbstractItemView.SingleSelection)
        v.addWidget(self.list_widget, stretch=1)

        self.count_lbl = QLabel()
        self.count_lbl.setStyleSheet(f"color: {TEXT_DIM}; font-size: 11px;")
        v.addWidget(self.count_lbl)

        self._refresh_list()

        foot = QHBoxLayout()
        foot.addStretch(1)
        cancel_btn = QPushButton("Cancel")
        cancel_btn.clicked.connect(self.reject)
        foot.addWidget(cancel_btn)

        self.save_btn = QPushButton("Save & Play Playlist")
        self.save_btn.setStyleSheet(
            f"background: {PRIMARY}; color: {ON_PRIMARY}; border: none;"
            f"border-radius: 16px; padding: 7px 20px; font-weight: 700;"
        )
        self.save_btn.clicked.connect(self._on_save)
        foot.addWidget(self.save_btn)
        v.addLayout(foot)

    def _refresh_list(self):
        self.list_widget.clear()
        for i, p in enumerate(self._paths, start=1):
            item = QListWidgetItem(f"{i:02d}.  {os.path.basename(p)}")
            item.setToolTip(p)
            self.list_widget.addItem(item)
        self._update_count()

    def _update_count(self):
        self.count_lbl.setText(f"{len(self._paths)} item(s) in playlist")

    def _add_files(self):
        ext_glob = " ".join(f"*{e}" for e in sorted(MEDIA_EXTS))
        files, _ = QFileDialog.getOpenFileNames(
            self, "Add Media to Playlist", "",
            f"Media Files ({ext_glob});;All Files (*.*)"
        )
        if files:
            self._paths.extend([f for f in files if os.path.isfile(f)])
            self._refresh_list()

    def _add_folder(self):
        folder = QFileDialog.getExistingDirectory(self, "Add Folder to Playlist")
        if folder:
            found = scan_media_folder(folder)
            if not found:
                QMessageBox.information(self, "Empty Folder", "No supported video or audio files found in that folder.")
                return
            self._paths.extend(found)
            self._refresh_list()

    def _move(self, delta: int):
        row = self.list_widget.currentRow()
        if row < 0:
            return
        new_row = row + delta
        if 0 <= new_row < len(self._paths):
            self._paths[row], self._paths[new_row] = self._paths[new_row], self._paths[row]
            self._refresh_list()
            self.list_widget.setCurrentRow(new_row)

    def _remove_selected(self):
        row = self.list_widget.currentRow()
        if 0 <= row < len(self._paths):
            self._paths.pop(row)
            self._refresh_list()

    def _on_save(self):
        if not self.name_edit.text().strip():
            self.name_edit.setText(f"Playlist {time.strftime('%Y-%m-%d %H.%M')}")
        if not self._paths:
            QMessageBox.information(self, "No Media", "Add at least one file before saving the playlist.")
            return
        self.accept()

    def result_data(self) -> tuple[str, list]:
        return self.name_edit.text().strip(), list(self._paths)


class PlaylistPanel(QWidget):
    play_index_requested = Signal(int)
    add_files_requested = Signal()
    add_folder_requested = Signal()
    create_playlist_requested = Signal()
    import_m3u_requested = Signal()
    export_m3u_requested = Signal()
    clear_requested = Signal()
    delete_saved_requested = Signal(str)
    saved_selected = Signal(str)
    repeat_cycled = Signal()
    shuffle_toggled = Signal()
    order_changed = Signal(list)
    remove_index_requested = Signal(int)
    close_requested = Signal()

    def __init__(self, icon_available: bool, parent=None):
        super().__init__(parent)
        self.icon_available = icon_available
        self.setObjectName("PlaylistPanel")
        self.setAttribute(Qt.WA_NativeWindow)
        self.setAttribute(Qt.WA_OpaquePaintEvent, True)
        self.setAutoFillBackground(False)

        v = QVBoxLayout(self)
        v.setContentsMargins(12, 12, 12, 12)
        v.setSpacing(10)

        hdr = QHBoxLayout()
        hdr.setSpacing(6)
        title = QLabel("Playlist")
        title.setFont(QFont(pick_font(FONT_DISP, FONT_UI), 13, QFont.Bold))
        title.setStyleSheet(f"color: {TEXT}; background: transparent;")
        hdr.addWidget(title)
        hdr.addStretch(1)

        self.new_btn = QPushButton("+ New")
        self.new_btn.setCursor(Qt.PointingHandCursor)
        self.new_btn.setToolTip("Create a new named playlist")
        self.new_btn.setFixedHeight(26)
        self.new_btn.setStyleSheet(
            f"background: {PRIMARY}; color: {ON_PRIMARY}; border: none;"
            f"border-radius: 13px; padding: 0 11px; font-size: 11px; font-weight: 700;"
        )
        self.new_btn.clicked.connect(self.create_playlist_requested.emit)
        hdr.addWidget(self.new_btn)

        close_btn = QPushButton("close" if icon_available else "×")
        if icon_available:
            close_btn.setFont(make_icon_font(17))
        close_btn.setFixedSize(26, 26)
        close_btn.setCursor(Qt.PointingHandCursor)
        close_btn.setToolTip("Hide playlist (L)")
        close_btn.setStyleSheet(
            f"QPushButton {{ background: transparent; color: {TEXT_DIM}; border: none; border-radius: 13px; }}"
            f"QPushButton:hover {{ background: {SURFACE_HI}; color: {PRIMARY}; }}"
        )
        close_btn.clicked.connect(self.close_requested.emit)
        hdr.addWidget(close_btn)
        v.addLayout(hdr)

        saved_row = QHBoxLayout()
        saved_row.setSpacing(6)
        self.saved_combo = QComboBox()
        self.saved_combo.setStyleSheet(
            f"QComboBox {{ background: {SURFACE_HI}; color: {TEXT}; border: 1px solid {BORDER};"
            f"border-radius: 8px; padding: 5px 8px; font-size: 12px; }}"
            f"QComboBox:hover {{ border-color: {PRIMARY}; }}"
            f"QComboBox QAbstractItemView {{ background: {SURFACE}; color: {TEXT};"
            f"selection-background-color: {PRIMARY}; selection-color: {ON_PRIMARY}; }}"
        )
        self.saved_combo.activated.connect(self._on_saved_picked)
        saved_row.addWidget(self.saved_combo, stretch=1)

        self.del_saved_btn = QPushButton("delete" if icon_available else "Del")
        if icon_available:
            self.del_saved_btn.setFont(make_icon_font(16))
        self.del_saved_btn.setFixedSize(28, 28)
        self.del_saved_btn.setToolTip("Delete selected saved playlist")
        self.del_saved_btn.setStyleSheet(
            f"QPushButton {{ background: {SURFACE_HI}; color: {TEXT_DIM}; border: 1px solid {BORDER}; border-radius: 8px; }}"
            f"QPushButton:hover {{ border-color: {ERROR_COLOR}; color: {ERROR_COLOR}; }}"
            f"QPushButton:disabled {{ color: {OUTLINE}; border-color: {BORDER}; opacity: 0.4; }}"
        )
        self.del_saved_btn.clicked.connect(self._on_delete_saved)
        saved_row.addWidget(self.del_saved_btn)
        v.addLayout(saved_row)

        tools = QHBoxLayout()
        tools.setSpacing(4)
        for name, fallback, tip, sig in [
            ("add", "+", "Add files to queue", self.add_files_requested),
            ("create_new_folder", "Dir", "Add folder to queue", self.add_folder_requested),
            ("file_open", "Open", "Import .m3u playlist", self.import_m3u_requested),
            ("save", "Save", "Export queue as .m3u", self.export_m3u_requested),
            ("delete_sweep", "Clr", "Clear current queue", self.clear_requested),
        ]:
            b = QPushButton(name if icon_available else fallback)
            if icon_available:
                b.setFont(make_icon_font(18))
            b.setFixedSize(30, 30)
            b.setToolTip(tip)
            b.setCursor(Qt.PointingHandCursor)
            b.setStyleSheet(
                f"QPushButton {{ background: {SURFACE_HI}; color: {TEXT_DIM}; border: 1px solid {BORDER}; border-radius: 8px; }}"
                f"QPushButton:hover {{ border-color: {PRIMARY}; color: {PRIMARY}; }}"
            )
            b.clicked.connect(sig.emit)
            tools.addWidget(b)

        tools.addStretch(1)

        self.shuffle_btn = QPushButton("shuffle" if icon_available else "Shf")
        if icon_available:
            self.shuffle_btn.setFont(make_icon_font(18))
        self.shuffle_btn.setFixedSize(30, 30)
        self.shuffle_btn.setCursor(Qt.PointingHandCursor)
        self.shuffle_btn.clicked.connect(self.shuffle_toggled.emit)
        tools.addWidget(self.shuffle_btn)

        self.repeat_btn = QPushButton("repeat" if icon_available else "Rpt")
        if icon_available:
            self.repeat_btn.setFont(make_icon_font(18))
        self.repeat_btn.setFixedSize(30, 30)
        self.repeat_btn.setCursor(Qt.PointingHandCursor)
        self.repeat_btn.clicked.connect(self.repeat_cycled.emit)
        tools.addWidget(self.repeat_btn)

        v.addLayout(tools)

        self.list_widget = QListWidget()
        self.list_widget.setDragDropMode(QAbstractItemView.InternalMove)
        self.list_widget.setDefaultDropAction(Qt.MoveAction)
        self.list_widget.setContextMenuPolicy(Qt.CustomContextMenu)
        self.list_widget.customContextMenuRequested.connect(self._open_item_menu)
        self.list_widget.itemDoubleClicked.connect(
            lambda item: self.play_index_requested.emit(self.list_widget.row(item))
        )
        self.list_widget.model().rowsMoved.connect(self._on_rows_moved)
        self.list_widget.setStyleSheet(
            f"QListWidget {{ background: {SURFACE_LOW}; border: 1px solid {BORDER};"
            f"border-radius: 10px; padding: 4px; outline: none; }}"
            f"QListWidget::item {{ padding: 7px 8px; border-radius: 6px; color: {TEXT_DIM}; }}"
            f"QListWidget::item:hover {{ background: {SURFACE_HI}; color: {TEXT}; }}"
            f"QListWidget::item:selected {{ background: {SURFACE_TOP}; color: {PRIMARY}; }}"
        )
        v.addWidget(self.list_widget, stretch=1)

        self.footer_lbl = QLabel("0 items")
        self.footer_lbl.setStyleSheet(f"color: {OUTLINE}; font-size: 11px; background: transparent;")
        v.addWidget(self.footer_lbl)

    def paintEvent(self, event):
        p = QPainter(self)
        p.fillRect(self.rect(), QColor(SURFACE))
        p.setPen(QPen(QColor(BORDER), 1))
        p.drawLine(0, 0, 0, self.height())
        p.end()

    def set_saved_playlists(self, items: list, active_slug: str = ""):
        self.saved_combo.blockSignals(True)
        self.saved_combo.clear()
        self.saved_combo.addItem("Current Queue", "")
        sel_idx = 0
        for i, (slug, name, count) in enumerate(items, start=1):
            self.saved_combo.addItem(f"{name} ({count})", slug)
            if slug == active_slug:
                sel_idx = i
        self.saved_combo.setCurrentIndex(sel_idx)
        self.saved_combo.blockSignals(False)
        self.del_saved_btn.setEnabled(bool(active_slug))

    def _on_saved_picked(self, index: int):
        slug = self.saved_combo.itemData(index) or ""
        self.del_saved_btn.setEnabled(bool(slug))
        if slug:
            self.saved_selected.emit(slug)

    def _on_delete_saved(self):
        slug = self.saved_combo.currentData() or ""
        if slug:
            self.delete_saved_requested.emit(slug)

    def set_tracks(self, paths: list, current_index: int):
        self.list_widget.clear()
        for i, path in enumerate(paths):
            prefix = "▶ " if i == current_index else f"{i + 1:02d}. "
            item = QListWidgetItem(prefix + os.path.basename(path))
            item.setData(Qt.UserRole, path)
            item.setToolTip(path)
            if i == current_index:
                item.setForeground(QColor(PRIMARY))
                f = item.font()
                f.setBold(True)
                item.setFont(f)
            self.list_widget.addItem(item)
        self.footer_lbl.setText(f"{len(paths)} track(s)")

    def update_modes(self, repeat_mode: str, shuffle: bool):
        if self.icon_available:
            self.repeat_btn.setText("repeat_one" if repeat_mode == 'one' else "repeat")
        else:
            self.repeat_btn.setText("Rpt1" if repeat_mode == 'one' else "Rpt")
        rep_active = repeat_mode != 'off'
        self.repeat_btn.setToolTip(f"Repeat: {repeat_mode.capitalize()} (click to cycle)")
        self.repeat_btn.setStyleSheet(
            f"QPushButton {{ background: {SURFACE_TOP if rep_active else SURFACE_HI};"
            f"color: {PRIMARY if rep_active else TEXT_DIM};"
            f"border: 1px solid {PRIMARY if rep_active else BORDER}; border-radius: 8px; }}"
        )
        self.shuffle_btn.setToolTip("Shuffle: On" if shuffle else "Shuffle: Off")
        self.shuffle_btn.setStyleSheet(
            f"QPushButton {{ background: {SURFACE_TOP if shuffle else SURFACE_HI};"
            f"color: {PRIMARY if shuffle else TEXT_DIM};"
            f"border: 1px solid {PRIMARY if shuffle else BORDER}; border-radius: 8px; }}"
        )

    def _on_rows_moved(self, *_args):
        reordered = []
        for i in range(self.list_widget.count()):
            p = self.list_widget.item(i).data(Qt.UserRole)
            if p:
                reordered.append(p)
        self.order_changed.emit(reordered)

    def _open_item_menu(self, pos):
        item = self.list_widget.itemAt(pos)
        if not item:
            return
        row = self.list_widget.row(item)
        menu = QMenu(self)
        menu.addAction("Play Now").triggered.connect(lambda: self.play_index_requested.emit(row))
        menu.addAction("Remove from Playlist").triggered.connect(lambda: self.remove_index_requested.emit(row))
        menu.exec(self.list_widget.mapToGlobal(pos))


# ==================================================================
# About dialog
# ==================================================================

class AboutDialog(QDialog):
    def __init__(self, parent=None, mpv_ver: str = "libmpv"):
        super().__init__(parent)
        self.setWindowTitle("About Chalchitra")
        self.setModal(True)
        self.setFixedWidth(450)
        self.setStyleSheet(f"QDialog {{ background: {BG}; }}")

        v = QVBoxLayout(self)
        v.setContentsMargins(24, 22, 24, 20)
        v.setSpacing(0)

        logo_pm = render_svg_pixmap(LOGO_SVG, 144)
        logo_pm.setDevicePixelRatio(2.0)
        logo = QLabel()
        logo.setPixmap(logo_pm)
        logo.setFixedSize(72, 72)
        logo.setAlignment(Qt.AlignCenter)
        logo.setStyleSheet("background: transparent;")
        v.addWidget(logo, alignment=Qt.AlignHCenter)
        v.addSpacing(12)

        name = QLabel("Chalchitra")
        name.setAlignment(Qt.AlignCenter)
        name.setFont(QFont(pick_font(FONT_DISP, FONT_UI), 21, QFont.Bold))
        name.setStyleSheet(f"color: {TEXT}; background: transparent;")
        v.addWidget(name)
        v.addSpacing(4)

        tagline = QLabel("Minimal, privacy-first, 100% offline media player")
        tagline.setAlignment(Qt.AlignCenter)
        tagline.setStyleSheet(f"color: {TEXT_DIM}; font-size: 12px; background: transparent;")
        v.addWidget(tagline)
        v.addSpacing(16)

        info = QLabel(
            "<div style='line-height: 1.75;'>"
            f"<span style='color:{TEXT_DIM};'>Version</span> "
            f"<span style='color:{PRIMARY}; font-weight:700;'>{APP_VERSION}</span><br>"
            f"<span style='color:{TEXT_DIM};'>Developed by</span> "
            f"<span style='color:{TEXT}; font-weight:600;'>AirSilo</span><br>"
            f"<span style='color:{TEXT_DIM};'>Website</span> "
            f"<a href='{APP_URL}' style='color:{SECONDARY}; text-decoration:none;'>{APP_URL}</a><br>"
            f"<span style='color:{TEXT_DIM};'>Licence</span> "
            f"<span style='color:{TEXT};'>GNU General Public License v3.0</span><br>"
            f"<span style='color:{TEXT_DIM};'>Playback engine</span> "
            f"<span style='color:{TEXT};'>{mpv_ver}</span><br>"
            f"<span style='color:{TEXT_DIM};'>UI toolkit</span> "
            f"<span style='color:{TEXT};'>Qt 6 (PySide6)</span>"
            "</div>"
        )
        info.setAlignment(Qt.AlignLeft | Qt.AlignTop)
        info.setOpenExternalLinks(True)
        info.setTextFormat(Qt.RichText)
        info.setStyleSheet("background: transparent; font-size: 12px;")

        info_wrap = QWidget()
        info_wrap.setStyleSheet(
            f"background: {SURFACE}; border: 1px solid {BORDER_HI}; border-radius: 12px;"
        )
        wrap_layout = QVBoxLayout(info_wrap)
        wrap_layout.setContentsMargins(16, 14, 16, 14)
        wrap_layout.addWidget(info)
        v.addWidget(info_wrap)
        v.addSpacing(14)

        legal = QLabel(
            "Free and open source software. Zero telemetry, zero analytics, zero network calls."
        )
        legal.setWordWrap(True)
        legal.setAlignment(Qt.AlignCenter)
        legal.setStyleSheet(f"color: {OUTLINE}; font-size: 11px; background: transparent;")
        v.addWidget(legal)
        v.addSpacing(18)

        btn_row = QHBoxLayout()
        btn_row.addStretch(1)
        close_btn = QPushButton("Close")
        close_btn.setFixedHeight(34)
        close_btn.setMinimumWidth(96)
        close_btn.setCursor(Qt.PointingHandCursor)
        close_btn.setStyleSheet(f"""
            QPushButton {{
                background: {PRIMARY}; color: {ON_PRIMARY};
                border: none; border-radius: 17px;
                padding: 0 22px; font-size: 13px; font-weight: 700;
            }}
            QPushButton:hover {{ background: {PRIMARY_HOVER}; }}
        """)
        close_btn.clicked.connect(self.accept)
        btn_row.addWidget(close_btn)
        v.addLayout(btn_row)


# ==================================================================
# Title bar & Control bar
# ==================================================================

class TitleBar(QWidget):
    def __init__(self, window, logo_pixmap, icon_available: bool):
        super().__init__(window)
        self.window = window
        self.icon_available = icon_available
        self.setObjectName("TitleBar")
        self.setAttribute(Qt.WA_NativeWindow)
        self.setAttribute(Qt.WA_OpaquePaintEvent, True)
        self.setAutoFillBackground(False)

        self._drag_press = None
        self._drag_window_start = None
        self._was_maximized_on_press = False

        h = QHBoxLayout(self)
        h.setContentsMargins(10, 0, 2, 0)
        h.setSpacing(8)

        if logo_pixmap is not None:
            logo = QLabel()
            logo.setPixmap(logo_pixmap)
            logo.setFixedSize(24, 24)
            logo.setStyleSheet("background: transparent;")
            h.addWidget(logo)

        self.title_label = QLabel("Chalchitra")
        self.title_label.setObjectName("TitleLabel")
        self.title_label.setFont(QFont(pick_font(FONT_DISP, FONT_UI), 13, QFont.Bold))
        self.title_label.setStyleSheet(f"color: {TEXT}; background: transparent;")
        h.addWidget(self.title_label)

        self.ver_tag = QLabel(f"v{APP_VERSION}")
        self.ver_tag.setFont(make_mono_font(10))
        self.ver_tag.setStyleSheet(
            f"color: {OUTLINE}; background: transparent; border: none; padding: 0;"
        )
        h.addWidget(self.ver_tag)
        h.addStretch(1)

        self.menu_btn = self._win_button("menu", "☰", "Menu", 18)
        self.menu_btn.clicked.connect(self._open_menu)
        h.addWidget(self.menu_btn)

        self.about_btn = self._win_button("info", "i", "About Chalchitra", 18)
        self.about_btn.clicked.connect(self.window._open_about_dialog)
        h.addWidget(self.about_btn)

        self.min_btn = self._win_button("remove", "—", "Minimize", 16)
        self.min_btn.clicked.connect(self.window.showMinimized)
        h.addWidget(self.min_btn)

        self.max_btn = self._win_button("crop_square", "□", "Maximize", 14)
        self.max_btn.clicked.connect(self.window._toggle_maximize)
        h.addWidget(self.max_btn)

        self.close_btn = self._win_button("close", "×", "Close", 16, is_close=True)
        self.close_btn.clicked.connect(self.window.close)
        h.addWidget(self.close_btn)

    def paintEvent(self, event):
        p = QPainter(self)
        p.fillRect(self.rect(), QColor(NAV_BG))
        p.end()

    def _win_button(self, icon_name, fallback, tooltip, font_size, is_close=False):
        btn = QPushButton(icon_name if self.icon_available else fallback)
        btn.setObjectName("CloseBtn" if is_close else "WinBtn")
        btn.setToolTip(tooltip)
        btn.setFixedSize(44 if is_close else 40, TITLE_H)
        if self.icon_available:
            btn.setFont(make_icon_font(font_size))
        return btn

    def _open_menu(self):
        menu = QMenu(self)
        a = menu.addAction("Open Media…")
        a.setShortcut("Ctrl+O")
        a.triggered.connect(self.window._open_file_dialog)

        f = menu.addAction("Open Folder…")
        f.triggered.connect(self.window._open_folder_dialog)

        menu.addSeparator()
        cp = menu.addAction("Create Playlist…")
        cp.triggered.connect(self.window._open_create_playlist_dialog)
        tp = menu.addAction("Toggle Playlist Panel")
        tp.setShortcut("L")
        tp.triggered.connect(self.window._toggle_playlist_panel)

        menu.addSeparator()
        snap_act = menu.addAction("Take Snapshot (PNG)")
        snap_act.setShortcut("S")
        snap_act.triggered.connect(lambda: self.window._take_snapshot(with_subs=True))

        wp_act = menu.addAction("Set Current Frame as Wallpaper")
        wp_act.triggered.connect(self.window._set_as_wallpaper)

        rec_label = "Stop Recording" if self.window._is_recording else "Start Recording (.mkv)"
        rec_act = menu.addAction(rec_label)
        rec_act.setShortcut("R")
        rec_act.triggered.connect(self.window._toggle_recording)

        menu.addSeparator()
        insp_act = menu.addAction("Media Inspector…")
        insp_act.setShortcut("Ctrl+I")
        insp_act.triggered.connect(self.window._open_media_inspector)

        sync_act = menu.addAction("Manual Audio Sync…")
        sync_act.setShortcut("D")
        sync_act.triggered.connect(self.window._open_audio_sync_dialog)

        sub_act = menu.addAction("Subtitle Settings…")
        sub_act.setShortcut("Shift+V")
        sub_act.triggered.connect(self.window._open_subtitle_settings)

        ext_sub = menu.addAction("Load External Subtitle…")
        ext_sub.triggered.connect(self.window._open_subtitle_file_dialog)

        menu.addSeparator()
        resume_act = menu.addAction("Remember playback position")
        resume_act.setCheckable(True)
        resume_act.setChecked(self.window._resume_enabled())
        resume_act.triggered.connect(self.window._toggle_resume_enabled)

        menu.addSeparator()
        about_act = menu.addAction("About Chalchitra")
        about_act.triggered.connect(self.window._open_about_dialog)
        menu.addSeparator()

        q = menu.addAction("Quit")
        q.setShortcut("Ctrl+Q")
        q.triggered.connect(self.window.close)
        pos = self.menu_btn.mapToGlobal(QPoint(0, self.menu_btn.height()))
        menu.exec(pos)

    def set_title(self, text: str):
        self.title_label.setText(text)

    def set_maximized(self, is_max: bool):
        if self.icon_available:
            self.max_btn.setText("filter_none" if is_max else "crop_square")
        else:
            self.max_btn.setText("❐" if is_max else "□")

    def mousePressEvent(self, event):
        if event.button() == Qt.LeftButton:
            self._drag_press = event.globalPosition().toPoint()
            self._drag_window_start = self.window.frameGeometry().topLeft()
            self._was_maximized_on_press = self.window._is_maximized
            event.accept()

    def mouseMoveEvent(self, event):
        if self._drag_press is None or not (event.buttons() & Qt.LeftButton):
            return
        current = event.globalPosition().toPoint()
        delta = current - self._drag_press
        if self._was_maximized_on_press:
            if abs(delta.x()) < 6 and abs(delta.y()) < 6:
                return
            self.window._restore_from_max()
            self._was_maximized_on_press = False
            self._drag_press = current
            self._drag_window_start = self.window.frameGeometry().topLeft()
            return
        self.window.move(self._drag_window_start + delta)
        event.accept()

    def mouseReleaseEvent(self, event):
        self._drag_press = None
        self._drag_window_start = None
        self._was_maximized_on_press = False
        super().mouseReleaseEvent(event)

    def mouseDoubleClickEvent(self, event):
        if event.button() == Qt.LeftButton:
            self.window._toggle_maximize()
            event.accept()


class ControlBar(QWidget):
    def paintEvent(self, event):
        p = QPainter(self)
        p.fillRect(self.rect(), QColor(NAV_BG))
        p.setPen(QPen(QColor("#16141E"), 1))
        p.drawLine(0, 0, self.width(), 0)
        p.end()


# ==================================================================
# Main window
# ==================================================================

class ChalchitraWindow(QWidget):
    context_menu_requested = Signal()
    fullscreen_requested = Signal()
    zoom_wheel_requested = Signal(float)

    def __init__(self, icon_available: bool, settings: QSettings):
        super().__init__()
        self.setObjectName("ChalchitraRoot")
        self.setWindowTitle(f"Chalchitra v{APP_VERSION}")
        self.resize(1280, 740)
        self.setMinimumSize(940, 480)
        self.setAcceptDrops(True)

        self.icon_available = icon_available
        self.settings = settings
        self._current_file = None
        self._is_maximized = False
        self._normal_geometry = None
        self._speed = float(settings.value("playback/speed", 1.0))
        self._remaining_time_mode = settings.value("ui/remaining_time", False, type=bool)
        self._playlist_open = False
        self._active_saved_slug = ""
        self._repeat_mode = settings.value("playlist/repeat", "off", type=str)
        if self._repeat_mode not in REPEAT_MODES:
            self._repeat_mode = "off"
        self._shuffle = settings.value("playlist/shuffle", False, type=bool)

        # Resume & EOF
        self._pending_resume = None
        self._save_counter = 0
        self._pending_eof_clear = False

        # Video transform / tools state
        hdr = settings.value("playback/hdr_mode", "auto", type=str)
        self._hdr_mode = hdr if hdr in HDR_MODES else "auto"
        self._flip_h = False
        self._flip_v = False
        self._rotate_deg = 0
        self._aspect_label = "Auto"
        self._zoom = 0.0
        self._is_recording = False
        self._rec_path = ""
        self._rec_start = 0.0
        self._chapters_signature = None

        self._playlist = []
        self._playlist_index = -1

        self._audio_sync_dialog = None

        # Timeline thumbnail cache + worker
        self._thumb_cache = {}
        self._last_scrub_sec = -1
        self._last_scrub_req = 0.0
        self._thumb_popup = TimelinePreviewPopup(self)
        self._thumb_worker = ThumbnailWorker(self)
        self._thumb_worker.thumbnail_ready.connect(self._on_thumbnail_ready)
        self._thumb_worker.start()

        # Floating OSD Pill
        self._osd = OsdOverlay(self)

        self._last_cursor_pos = None
        self._last_activity = 0.0
        self._bars_visible = True
        self._last_toggle_time = 0.0
        self._cursor_hidden = False

        self._start_maximized = settings.value("window/maximized", False, type=bool)
        self._start_x = settings.value("window/x", None, type=int)
        self._start_y = settings.value("window/y", None, type=int)
        self._start_w = settings.value("window/w", None, type=int)
        self._start_h = settings.value("window/h", None, type=int)

        self.setWindowFlags(Qt.Window | Qt.FramelessWindowHint)

        # ---- Native children ----
        self.video_container = VideoSurface(self)
        self.video_container.double_clicked.connect(self._toggle_fullscreen)

        welcome_logo = render_svg_pixmap(LOGO_SVG, 192)
        welcome_logo.setDevicePixelRatio(2.0)
        self.welcome_page = WelcomeOverlay(welcome_logo, icon_available, parent=self)
        self.welcome_page.import_requested.connect(self._open_file_dialog)
        self.welcome_page.folder_requested.connect(self._open_folder_dialog)
        self.welcome_page.create_playlist_requested.connect(self._open_create_playlist_dialog)
        self.welcome_page.files_dropped.connect(self._handle_dropped_paths)

        logo_pixmap = render_svg_pixmap(LOGO_SVG, 48)
        logo_pixmap.setDevicePixelRatio(2.0)
        self.title_bar = TitleBar(self, logo_pixmap, icon_available)

        self.control_bar = self._build_control_bar()

        self.playlist_panel = PlaylistPanel(icon_available, parent=self)
        self.playlist_panel.hide()
        self.playlist_panel.play_index_requested.connect(self._playlist_play_index)
        self.playlist_panel.add_files_requested.connect(self._playlist_add_files_dialog)
        self.playlist_panel.add_folder_requested.connect(self._playlist_add_folder_dialog)
        self.playlist_panel.create_playlist_requested.connect(self._open_create_playlist_dialog)
        self.playlist_panel.import_m3u_requested.connect(self._import_m3u_dialog)
        self.playlist_panel.export_m3u_requested.connect(self._export_m3u_dialog)
        self.playlist_panel.clear_requested.connect(self._clear_playlist)
        self.playlist_panel.delete_saved_requested.connect(self._delete_saved_playlist)
        self.playlist_panel.saved_selected.connect(self._load_saved_playlist)
        self.playlist_panel.repeat_cycled.connect(self._cycle_repeat_mode)
        self.playlist_panel.shuffle_toggled.connect(self._toggle_shuffle)
        self.playlist_panel.order_changed.connect(self._on_playlist_reordered)
        self.playlist_panel.remove_index_requested.connect(self._remove_playlist_index)
        self.playlist_panel.close_requested.connect(self._toggle_playlist_panel)
        self._refresh_saved_playlists_ui()
        self.playlist_panel.update_modes(self._repeat_mode, self._shuffle)

        self._size_grip = QSizeGrip(self)
        self._size_grip.setFixedSize(16, 16)

        # ---- Animations ----
        self._anim_title = QPropertyAnimation(self.title_bar, b"geometry", self)
        self._anim_title.setDuration(220)
        self._anim_title.setEasingCurve(QEasingCurve.OutCubic)
        self._anim_title.finished.connect(self._after_title_anim)

        self._anim_control = QPropertyAnimation(self.control_bar, b"geometry", self)
        self._anim_control.setDuration(220)
        self._anim_control.setEasingCurve(QEasingCurve.OutCubic)
        self._anim_control.finished.connect(self._after_control_anim)

        self._cursor_timer = QTimer(self)
        self._cursor_timer.setInterval(80)
        self._cursor_timer.timeout.connect(self._check_cursor_fullscreen)

        self._create_shortcuts()
        self._set_controls_enabled(False)

        self._ui_timer = QTimer(self)
        self._ui_timer.setInterval(200)
        self._ui_timer.timeout.connect(self._update_ui)
        self._ui_timer.start()

        self.context_menu_requested.connect(self._show_workspace_context_menu)
        self.fullscreen_requested.connect(self._toggle_fullscreen)
        self.zoom_wheel_requested.connect(self._adjust_zoom)

        self.show_welcome(True)
        QTimer.singleShot(0, self._layout_children)
        QTimer.singleShot(0, self._init_player)

    # ==============================================================
    # OSD Helper & Move/Hide events
    # ==============================================================

    def show_osd(self, icon_name: str, text: str, duration_ms: int = 1600):
        self._osd.show_message(icon_name if self.icon_available else "", text, duration_ms)

    def moveEvent(self, event):
        super().moveEvent(event)
        if self._osd.isVisible():
            self._osd.reposition()

    def changeEvent(self, event):
        if event.type() == QEvent.WindowStateChange and self.isMinimized():
            self._osd.hide()
            self._thumb_popup.hide()
        super().changeEvent(event)

    # ==============================================================
    # Single-instance IPC receiver
    # ==============================================================

    def receive_ipc_paths(self, paths: list):
        self._handle_dropped_paths(paths)
        if self.isMinimized():
            self.showNormal()
        self.raise_()
        self.activateWindow()

    # ==============================================================
    # Window geometry persistence
    # ==============================================================

    def _apply_startup_window_state(self):
        if self._start_maximized:
            self._normal_geometry = self.geometry()
            self.showMaximized()
            self._is_maximized = True
            self.title_bar.set_maximized(True)
            self._size_grip.setVisible(False)
            self._layout_children()
            return
        if None in (self._start_x, self._start_y, self._start_w, self._start_h):
            return
        if self._start_w < 940 or self._start_h < 480:
            return
        rect = QRect(self._start_x, self._start_y, self._start_w, self._start_h)
        try:
            for screen in QApplication.screens():
                if screen.availableGeometry().intersects(rect):
                    self.setGeometry(rect)
                    self._layout_children()
                    return
        except Exception as e:
            print(f"Could not apply window geometry: {e}")

    def _save_window_geometry(self):
        if self.isFullScreen():
            return
        g = self._normal_geometry if (self._is_maximized and self._normal_geometry is not None) else self.geometry()
        self.settings.setValue("window/x", g.x())
        self.settings.setValue("window/y", g.y())
        self.settings.setValue("window/w", g.width())
        self.settings.setValue("window/h", g.height())
        self.settings.setValue("window/maximized", self._is_maximized)

    # ==============================================================
    # Resume helpers
    # ==============================================================

    def _resume_enabled(self) -> bool:
        return self.settings.value("playback/resume_enabled", True, type=bool)

    def _resume_key(self, path: str) -> str:
        try:
            st = os.stat(path)
            sig = f"{os.path.abspath(path).lower()}|{st.st_size}|{int(st.st_mtime)}"
        except OSError:
            sig = os.path.abspath(path).lower()
        return hashlib.md5(sig.encode('utf-8')).hexdigest()

    def _get_resume_position(self, path: str):
        if not self._resume_enabled() or not path:
            return None
        try:
            pos = self.settings.value(f"resume/pos/{self._resume_key(path)}", None, type=float)
        except Exception:
            return None
        return pos if pos and pos > 0 else None

    def _save_resume_position(self, path, pos, dur):
        if not self._resume_enabled() or not path or pos is None or dur is None or dur <= 0:
            return
        if dur < RESUME_MIN_DURATION or pos < RESUME_MIN_POS or pos > dur - RESUME_END_MARGIN:
            return
        self.settings.setValue(f"resume/pos/{self._resume_key(path)}", float(pos))
        self.settings.setValue("resume/last_path", path)

    def _clear_resume_position(self, path: str):
        if not path:
            return
        try:
            self.settings.remove(f"resume/pos/{self._resume_key(path)}")
        except Exception:
            pass

    def _save_current_position(self):
        if self._pending_resume is not None or not self._current_file or not hasattr(self, 'player'):
            return
        try:
            if self.player.idle_active:
                return
            self._save_resume_position(self._current_file, self.player.time_pos, self.player.duration)
        except Exception:
            pass

    def _toggle_resume_enabled(self, checked: bool):
        self.settings.setValue("playback/resume_enabled", bool(checked))
        if not checked and self._current_file:
            self._clear_resume_position(self._current_file)

    # ==============================================================
    # Last folder & recent files
    # ==============================================================

    def _last_folder(self) -> str:
        folder = self.settings.value("playback/last_folder", "", type=str)
        return folder if (folder and os.path.isdir(folder)) else ""

    def _remember_folder(self, path: str):
        if not path:
            return
        folder = os.path.dirname(os.path.abspath(path))
        if os.path.isdir(folder):
            self.settings.setValue("playback/last_folder", folder)

    def _load_recent_files(self) -> list:
        val = self.settings.value("recent/files", [], type=list)
        return [p for p in val if isinstance(p, str) and os.path.isfile(p)] if isinstance(val, list) else []

    def _add_recent_file(self, path: str):
        if not path or not os.path.isfile(path):
            return
        path = os.path.abspath(path)
        recent = [p for p in self._load_recent_files() if p.lower() != path.lower()]
        recent.insert(0, path)
        self.settings.setValue("recent/files", recent[:MAX_RECENT_FILES])

    def _clear_recent_files(self):
        self.settings.setValue("recent/files", [])

    def _open_recent_file(self, path: str):
        if os.path.isfile(path):
            self._load_files([path])

    # ==============================================================
    # HDR helpers
    # ==============================================================

    def _hdr_icon(self):
        if self._hdr_mode == 'on':
            return ("hdr_on", "HDR+")
        if self._hdr_mode == 'off':
            return ("hdr_off", "SDR")
        return ("hdr_auto", "HDR")

    def _apply_hdr_mode(self, mode: str):
        if mode not in HDR_MODES:
            mode = 'auto'
        if not hasattr(self, 'player'):
            return
        try:
            if mode == 'on':
                self.player.target_colorspace_hint = 'yes'
            elif mode == 'off':
                self.player.target_colorspace_hint = 'no'
            else:
                try:
                    self.player.target_colorspace_hint = 'auto'
                except Exception:
                    self.player.target_colorspace_hint = 'no'
        except Exception as e:
            print(f"Could not apply HDR mode: {e}")

    def _set_hdr_mode(self, mode: str):
        if mode not in HDR_MODES:
            return
        self._hdr_mode = mode
        self.settings.setValue("playback/hdr_mode", mode)
        self._apply_hdr_mode(mode)
        self._update_hdr_button()
        self.show_osd("hdr_auto", f"HDR: {mode.upper()}")

    def _cycle_hdr(self):
        self._set_hdr_mode(HDR_MODES[(HDR_MODES.index(self._hdr_mode) + 1) % len(HDR_MODES)])

    def _update_hdr_button(self):
        if not hasattr(self, 'hdr_btn'):
            return
        name, emoji = self._hdr_icon()
        self.hdr_btn.setText(self.icon(name, emoji))
        self.hdr_btn.setToolTip(f"HDR mode: {self._hdr_mode.upper()} (H)")
        self.hdr_btn.setStyleSheet(f"color: {PRIMARY};" if self._hdr_mode == 'on' else "")

    # ==============================================================
    # Control bar (VLC-style progress above buttons)
    # ==============================================================

    def icon(self, material_name: str, emoji_fallback: str) -> str:
        return material_name if self.icon_available else emoji_fallback

    def _player_button(self, icon_name: str, emoji: str, tooltip: str, cb, primary: bool = False) -> QPushButton:
        btn = QPushButton(self.icon(icon_name, emoji))
        btn.setObjectName("PlayPrimaryBtn" if primary else "PlayerBtn")
        btn.setToolTip(tooltip)
        btn.setCursor(Qt.PointingHandCursor)
        btn.setFixedSize(36 if primary else 30, 36 if primary else 30)
        if self.icon_available:
            btn.setFont(make_icon_font(26 if primary else 20))
        btn.clicked.connect(cb)
        return btn

    def _current_duration(self) -> float:
        if not hasattr(self, 'player'):
            return 0.0
        try:
            return float(self.player.duration or 0.0)
        except Exception:
            return 0.0

    def _build_control_bar(self) -> ControlBar:
        bar = ControlBar(self)
        bar.setObjectName("ControlBar")
        bar.setAttribute(Qt.WA_NativeWindow)
        bar.setAttribute(Qt.WA_OpaquePaintEvent, True)
        bar.setAutoFillBackground(False)

        root_v = QVBoxLayout(bar)
        root_v.setContentsMargins(14, 6, 14, 8)
        root_v.setSpacing(6)

        # ---- ROW 1: Progress / Seek bar separated above buttons ----
        seek_row = QHBoxLayout()
        seek_row.setContentsMargins(0, 0, 0, 0)
        seek_row.setSpacing(10)

        self.current_time = QLabel("0:00")
        self.current_time.setObjectName("TimeLabel")
        self.current_time.setFont(make_mono_font(11))
        self.current_time.setFixedWidth(56)
        self.current_time.setAlignment(Qt.AlignRight | Qt.AlignVCenter)
        seek_row.addWidget(self.current_time)

        self.seek_slider = SeekSlider(Qt.Horizontal, self._current_duration)
        self.seek_slider.setObjectName("seekSlider")
        self.seek_slider.setRange(0, 1000)
        self.seek_slider.setValue(0)
        self.seek_slider.setFixedHeight(22)
        self.seek_slider.sliderReleased.connect(self._on_seek_released)
        self.seek_slider.sliderMoved.connect(self._on_seek_moved)
        self.seek_slider.hover_scrub.connect(self._on_seek_hover)
        self.seek_slider.hover_left.connect(self._on_seek_leave)
        seek_row.addWidget(self.seek_slider, stretch=1)

        self.total_time = ClickableLabel("0:00")
        self.total_time.setObjectName("TimeLabel")
        self.total_time.setFont(make_mono_font(11))
        self.total_time.setFixedWidth(64)
        self.total_time.setAlignment(Qt.AlignLeft | Qt.AlignVCenter)
        self.total_time.setCursor(Qt.PointingHandCursor)
        self.total_time.setToolTip("Click to toggle Total / Remaining time")
        self.total_time.clicked.connect(self._toggle_remaining_time)
        seek_row.addWidget(self.total_time)

        root_v.addLayout(seek_row)

        # ---- ROW 2: Bottom action controls ----
        btn_row = QHBoxLayout()
        btn_row.setContentsMargins(0, 0, 0, 0)
        btn_row.setSpacing(2)

        self.play_btn = self._player_button("play_arrow", "▶", "Play / Pause (Space)", self._toggle_pause, primary=True)
        btn_row.addWidget(self.play_btn, alignment=Qt.AlignVCenter)

        self.pl_prev_btn = self._player_button("skip_previous", "⏮", "Previous in Playlist (P)", self._playlist_prev)
        btn_row.addWidget(self.pl_prev_btn, alignment=Qt.AlignVCenter)

        self.stop_btn = self._player_button("stop", "■", "Stop", self._stop)
        btn_row.addWidget(self.stop_btn, alignment=Qt.AlignVCenter)

        self.pl_next_btn = self._player_button("skip_next", "⏭", "Next in Playlist (N)", self._playlist_next)
        btn_row.addWidget(self.pl_next_btn, alignment=Qt.AlignVCenter)

        self.prev_btn = self._player_button("replay_10", "⏪", "Back 10s", lambda: self._seek(-10))
        btn_row.addWidget(self.prev_btn, alignment=Qt.AlignVCenter)

        self.next_btn = self._player_button("forward_10", "⏩", "Forward 10s", lambda: self._seek(10))
        btn_row.addWidget(self.next_btn, alignment=Qt.AlignVCenter)

        btn_row.addSpacing(4)

        self.speed_btn = QPushButton(format_speed(self._speed))
        self.speed_btn.setObjectName("PillBtn")
        self.speed_btn.setFont(make_mono_font(11))
        self.speed_btn.setFixedHeight(26)
        self.speed_btn.setCursor(Qt.PointingHandCursor)
        self.speed_btn.setToolTip("Playback Speed ( [ / ] / \\ )")
        self.speed_btn.clicked.connect(self._open_speed_menu)
        btn_row.addWidget(self.speed_btn, alignment=Qt.AlignVCenter)

        self.sync_btn = QPushButton("Sync 0.00s")
        self.sync_btn.setObjectName("PillBtn")
        self.sync_btn.setFont(make_mono_font(11))
        self.sync_btn.setFixedHeight(26)
        self.sync_btn.setCursor(Qt.PointingHandCursor)
        self.sync_btn.setToolTip("Manual Audio Sync (D · J/K to nudge)")
        self.sync_btn.clicked.connect(self._open_audio_sync_dialog)
        btn_row.addWidget(self.sync_btn, alignment=Qt.AlignVCenter)

        self.aspect_btn = QPushButton("AR: Auto")
        self.aspect_btn.setObjectName("PillBtn")
        self.aspect_btn.setFont(make_mono_font(11))
        self.aspect_btn.setFixedHeight(26)
        self.aspect_btn.setCursor(Qt.PointingHandCursor)
        self.aspect_btn.setToolTip("Change Aspect Ratio")
        self.aspect_btn.clicked.connect(self._open_aspect_menu)
        btn_row.addWidget(self.aspect_btn, alignment=Qt.AlignVCenter)

        btn_row.addSpacing(2)

        self.flip_btn = self._player_button("flip", "⇄", "Flip / Rotate Video", self._open_flip_menu)
        btn_row.addWidget(self.flip_btn, alignment=Qt.AlignVCenter)

        self.snap_btn = self._player_button("photo_camera", "📷", "Snapshot (S)", lambda: self._take_snapshot(with_subs=True))
        btn_row.addWidget(self.snap_btn, alignment=Qt.AlignVCenter)

        self.rec_btn = self._player_button("fiber_manual_record", "●", "Record Playback (R)", self._toggle_recording)
        btn_row.addWidget(self.rec_btn, alignment=Qt.AlignVCenter)

        self.audio_btn = self._player_button("graphic_eq", "♫", "Audio track (A)", self._open_audio_menu)
        btn_row.addWidget(self.audio_btn, alignment=Qt.AlignVCenter)

        self.sub_btn = self._player_button("subtitles", "CC", "Subtitles (V)", self._open_subtitle_menu)
        btn_row.addWidget(self.sub_btn, alignment=Qt.AlignVCenter)

        hdr_icon_name, hdr_emoji = self._hdr_icon()
        self.hdr_btn = self._player_button(hdr_icon_name, hdr_emoji, "HDR mode (H)", self._cycle_hdr)
        btn_row.addWidget(self.hdr_btn, alignment=Qt.AlignVCenter)
        self._update_hdr_button()

        btn_row.addStretch(1)

        self.open_btn = self._player_button("folder_open", "📂", "Open Media (Ctrl+O)", self._open_file_dialog)
        btn_row.addWidget(self.open_btn, alignment=Qt.AlignVCenter)

        self.playlist_toggle_btn = self._player_button("queue_music", "☰", "Playlist Panel (L)", self._toggle_playlist_panel)
        btn_row.addWidget(self.playlist_toggle_btn, alignment=Qt.AlignVCenter)

        self.mute_btn = self._player_button("volume_up", "🔊", "Mute (M)", self._toggle_mute)
        btn_row.addWidget(self.mute_btn, alignment=Qt.AlignVCenter)

        self.volume_slider = QSlider(Qt.Horizontal)
        self.volume_slider.setObjectName("volumeSlider")
        self.volume_slider.setRange(0, 150)
        self.volume_slider.setValue(int(self.settings.value("playback/volume", 100)))
        self.volume_slider.setFixedSize(78, 22)
        self.volume_slider.setCursor(Qt.PointingHandCursor)
        self.volume_slider.valueChanged.connect(self._on_volume_changed)
        btn_row.addWidget(self.volume_slider, alignment=Qt.AlignVCenter)

        self.vol_label = QLabel(f"{self.volume_slider.value()}%")
        self.vol_label.setObjectName("VolLabel")
        self.vol_label.setFont(make_mono_font(10))
        self.vol_label.setFixedWidth(34)
        btn_row.addWidget(self.vol_label, alignment=Qt.AlignVCenter)

        self.fullscreen_btn = self._player_button("fullscreen", "⛶", "Fullscreen (F)", self._toggle_fullscreen)
        btn_row.addWidget(self.fullscreen_btn, alignment=Qt.AlignVCenter)

        root_v.addLayout(btn_row)
        return bar

    # ==============================================================
    # Manual layout
    # ==============================================================

    def _layout_children(self):
        w = self.width()
        h = self.height()
        full = self.isFullScreen()

        pl_w = PLAYLIST_W if (self._playlist_open and not full) else 0
        content_w = max(200, w - pl_w)

        if full:
            self.video_container.setGeometry(0, 0, w, h)
            self.welcome_page.setGeometry(0, 0, w, h)
            self.playlist_panel.hide()
        else:
            body_h = max(120, h - TITLE_H - CONTROL_H)
            self.video_container.setGeometry(0, TITLE_H, content_w, body_h)
            self.welcome_page.setGeometry(0, TITLE_H, content_w, body_h)
            if self._playlist_open:
                self.playlist_panel.setGeometry(content_w, TITLE_H, pl_w, body_h)
                self.playlist_panel.show()
                self.playlist_panel.raise_()
            else:
                self.playlist_panel.hide()

        if self._anim_title.state() != QPropertyAnimation.State.Running:
            ty = 0 if self._bars_visible else -TITLE_H
            self.title_bar.setGeometry(0, ty, w, TITLE_H)
        else:
            self.title_bar.setGeometry(0, self.title_bar.y(), w, TITLE_H)

        if self._anim_control.state() != QPropertyAnimation.State.Running:
            cy = (h - CONTROL_H) if self._bars_visible else h
            self.control_bar.setGeometry(0, cy, w, CONTROL_H)
        else:
            self.control_bar.setGeometry(0, self.control_bar.y(), w, CONTROL_H)

        self.video_container.lower()
        if self.welcome_page.isVisible():
            self.welcome_page.raise_()
        self.title_bar.raise_()
        self.control_bar.raise_()
        self._size_grip.move(w - 18, h - 18)
        self._size_grip.raise_()
        if self._osd.isVisible():
            self._osd.reposition()

    def resizeEvent(self, event):
        super().resizeEvent(event)
        self._layout_children()

    def show_welcome(self, show: bool):
        if show:
            self.welcome_page.show()
            self.welcome_page.raise_()
            self.video_container.set_playing(False)
        else:
            self.welcome_page.hide()
            self.video_container.set_playing(True)

    def _set_controls_enabled(self, enabled: bool):
        for w in (
            self.play_btn, self.stop_btn, self.prev_btn, self.next_btn,
            self.audio_btn, self.sub_btn, self.hdr_btn, self.speed_btn,
            self.sync_btn, self.aspect_btn, self.flip_btn, self.snap_btn,
            self.rec_btn, self.mute_btn, self.volume_slider, self.seek_slider,
            self.fullscreen_btn,
        ):
            w.setEnabled(enabled)
        self._update_playlist_nav_buttons()

    def _update_playlist_nav_buttons(self):
        has_pl = len(self._playlist) > 1
        self.pl_prev_btn.setEnabled(has_pl)
        self.pl_next_btn.setEnabled(has_pl)

    # ==============================================================
    # Shortcuts & Wheel Zoom
    # ==============================================================

    def _make_shortcut(self, key: str, cb):
        sc = QShortcut(QKeySequence(key), self)
        sc.setContext(Qt.WindowShortcut)
        sc.setAutoRepeat(False)
        sc.activated.connect(cb)
        return sc

    def _create_shortcuts(self):
        self._shortcuts = [
            self._make_shortcut("Space",      self._toggle_pause),
            self._make_shortcut("F",          self._toggle_fullscreen),
            self._make_shortcut("Esc",        self._handle_escape),
            self._make_shortcut("Left",       lambda: self._seek(-5)),
            self._make_shortcut("Right",      lambda: self._seek(5)),
            self._make_shortcut("Up",         lambda: self._seek(30)),
            self._make_shortcut("Down",       lambda: self._seek(-30)),
            self._make_shortcut("Shift+Up",   lambda: self._adjust_volume(5)),
            self._make_shortcut("Shift+Down", lambda: self._adjust_volume(-5)),
            self._make_shortcut("M",          self._toggle_mute),
            self._make_shortcut("+",          lambda: self._adjust_volume(5)),
            self._make_shortcut("=",          lambda: self._adjust_volume(5)),
            self._make_shortcut("-",          lambda: self._adjust_volume(-5)),
            self._make_shortcut("Ctrl+O",     self._open_file_dialog),
            self._make_shortcut("Ctrl+I",     self._open_media_inspector),
            self._make_shortcut("Ctrl+Q",     self.close),
            self._make_shortcut("Ctrl+0",     self._reset_zoom),
            self._make_shortcut("A",          self._cycle_audio),
            self._make_shortcut("V",          self._cycle_subtitle),
            self._make_shortcut("Shift+V",    self._open_subtitle_settings),
            self._make_shortcut("[",          lambda: self._step_speed(-0.25)),
            self._make_shortcut("]",          lambda: self._step_speed(0.25)),
            self._make_shortcut("\\",         lambda: self._set_speed(1.0)),
            self._make_shortcut("N",          self._playlist_next),
            self._make_shortcut("P",          self._playlist_prev),
            self._make_shortcut("H",          self._cycle_hdr),
            self._make_shortcut("L",          self._toggle_playlist_panel),
            self._make_shortcut("D",          self._open_audio_sync_dialog),
            self._make_shortcut("J",          lambda: self._adjust_audio_delay(-0.1)),
            self._make_shortcut("K",          lambda: self._adjust_audio_delay(0.1)),
            self._make_shortcut("Shift+J",    lambda: self._set_audio_delay(0.0)),
            self._make_shortcut("S",          lambda: self._take_snapshot(with_subs=True)),
            self._make_shortcut("R",          self._toggle_recording),
            self._make_shortcut("PgDown",     self._next_chapter),
            self._make_shortcut("PgUp",       self._prev_chapter),
        ]

    def wheelEvent(self, event):
        dy = event.angleDelta().y()
        if dy == 0:
            super().wheelEvent(event)
            return
        if event.modifiers() & Qt.ControlModifier:
            self._adjust_zoom(0.1 if dy > 0 else -0.1)
            event.accept()
            return
        if hasattr(self, 'player') and not self.player.idle_active:
            self._adjust_volume(5 if dy > 0 else -5)
            event.accept()
            return
        super().wheelEvent(event)

    # ==============================================================
    # Player initialization
    # ==============================================================

    def _init_player(self):
        wid = str(int(self.video_container.winId()))
        self.player = mpv.MPV(
            wid=wid,
            input_default_bindings=False,
            input_vo_keyboard=True,
            cursor_autohide='no',
            hwdec='auto-copy',
            keep_open='yes',
            volume_max=150,
            sub_fonts_dir=custom_fonts_dir(),
            log_handler=print,
            loglevel='warn',
        )
        self.player.volume = slider_to_mpv_volume(self.volume_slider.value())
        self.player.speed = self._speed
        self._apply_subtitle_settings(self._load_sub_settings())
        self._apply_hdr_mode(self._hdr_mode)

        try:
            self.player.register_key_binding("MBTN_RIGHT", lambda: self.context_menu_requested.emit())
            self.player.register_key_binding("MBTN_LEFT_DBL", lambda: self.fullscreen_requested.emit())
            self.player.register_key_binding("Ctrl+WHEEL_UP", lambda: self.zoom_wheel_requested.emit(0.1))
            self.player.register_key_binding("Ctrl+WHEEL_DOWN", lambda: self.zoom_wheel_requested.emit(-0.1))
        except Exception as e:
            print(f"Key binding notice: {e}")

        try:
            @self.player.property_observer('eof-reached')
            def _on_eof(_name, value):
                if value:
                    self._pending_eof_clear = True
        except Exception as e:
            print(f"Could not attach eof observer: {e}")

    def contextMenuEvent(self, event):
        self._show_workspace_context_menu()
        event.accept()

    # ==============================================================
    # Snapshot, Set as Wallpaper, Record, Flip, Aspect, Zoom, Inspector
    # ==============================================================

    def _take_snapshot(self, with_subs: bool = True):
        if not hasattr(self, 'player') or self.player.idle_active:
            return
        ts = time.strftime("%Y%m%d_%H%M%S")
        dest = os.path.join(screenshots_dir(), f"Chalchitra_{ts}.png")
        try:
            self.player.screenshot_to_file(dest, 'subtitles' if with_subs else 'video')
            self.show_osd("photo_camera", f"Snapshot saved: {os.path.basename(dest)}", 2200)
        except Exception as e:
            self.show_osd("error", f"Snapshot failed: {e}", 2400)

    def _set_as_wallpaper(self):
        if not hasattr(self, 'player') or self.player.idle_active:
            return
        if os.name != 'nt':
            self.show_osd("wallpaper", "Desktop wallpaper setting is Windows-only")
            return
        dest = os.path.join(wallpapers_dir(), "Chalchitra_wallpaper.png")
        try:
            self.player.screenshot_to_file(dest, 'video')
            ok = ctypes.windll.user32.SystemParametersInfoW(20, 0, dest, 3)
            if ok:
                self.show_osd("wallpaper", "Desktop wallpaper updated!", 2400)
            else:
                self.show_osd("error", "Could not apply desktop wallpaper", 2400)
        except Exception as e:
            self.show_osd("error", f"Wallpaper error: {e}", 2400)

    def _toggle_recording(self):
        if not hasattr(self, 'player') or self.player.idle_active:
            return
        if self._is_recording:
            self._stop_recording(show_toast=True)
        else:
            ts = time.strftime("%Y%m%d_%H%M%S")
            dest = os.path.join(recordings_dir(), f"Chalchitra_Rec_{ts}.mkv")
            try:
                self.player.stream_record = dest
                self._is_recording = True
                self._rec_path = dest
                self._rec_start = time.time()
                self._refresh_rec_button()
                self.show_osd("fiber_manual_record", f"Recording → {os.path.basename(dest)}", 2200)
            except Exception as e:
                self.show_osd("error", f"Record failed: {e}", 2400)

    def _stop_recording(self, show_toast: bool = True):
        if not self._is_recording:
            return
        saved = self._rec_path
        try:
            if hasattr(self, 'player'):
                self.player.stream_record = ""
        except Exception:
            pass
        self._is_recording = False
        self._rec_path = ""
        self._refresh_rec_button()
        if show_toast and saved:
            QTimer.singleShot(350, lambda p=saved: self._confirm_recording_saved(p))

    def _confirm_recording_saved(self, path: str):
        if os.path.isfile(path) and os.path.getsize(path) > 0:
            self.show_osd("save", f"Recording saved: {os.path.basename(path)}", 2500)
        else:
            self.show_osd("fiber_manual_record", "Recording stopped", 1800)

    def _refresh_rec_button(self):
        if self._is_recording:
            self.rec_btn.setStyleSheet(f"color: {REC_RED}; background: {SURFACE_HI};")
            self.rec_btn.setToolTip("Stop Recording (R)")
        else:
            self.rec_btn.setStyleSheet("")
            self.rec_btn.setToolTip("Record Playback (R)")

    def _open_flip_menu(self):
        menu = QMenu(self)
        h = menu.addAction("Flip & Rotate Video")
        h.setEnabled(False)
        menu.addSeparator()

        act_h = menu.addAction("Flip Horizontal (Mirror)")
        act_h.setCheckable(True)
        act_h.setChecked(self._flip_h)
        act_h.triggered.connect(lambda: self._toggle_flip('h'))

        act_v = menu.addAction("Flip Vertical")
        act_v.setCheckable(True)
        act_v.setChecked(self._flip_v)
        act_v.triggered.connect(lambda: self._toggle_flip('v'))

        menu.addSeparator()
        rot_grp = QActionGroup(menu)
        rot_grp.setExclusive(True)
        for deg in (0, 90, 180, 270):
            act = menu.addAction(f"Rotate {deg}°" if deg else "No Rotation (0°)")
            act.setCheckable(True)
            act.setChecked(self._rotate_deg == deg)
            rot_grp.addAction(act)
            act.triggered.connect(lambda _=False, d=deg: self._set_rotation(d))

        menu.addSeparator()
        menu.addAction("Reset Flip & Rotation").triggered.connect(self._reset_flip_rotate)
        pos = self.flip_btn.mapToGlobal(QPoint(0, -menu.sizeHint().height()))
        menu.exec(pos)

    def _apply_video_transforms(self):
        if not hasattr(self, 'player'):
            return
        filters = []
        if self._flip_h:
            filters.append("hflip")
        if self._flip_v:
            filters.append("vflip")
        try:
            self.player.vf = ",".join(filters)
            self.player.video_rotate = str(self._rotate_deg)
        except Exception as e:
            print(f"Transform error: {e}")
        active = self._flip_h or self._flip_v or self._rotate_deg != 0
        self.flip_btn.setStyleSheet(f"color: {PRIMARY}; background: {SURFACE_HI};" if active else "")

    def _toggle_flip(self, axis: str):
        if axis == 'h':
            self._flip_h = not self._flip_h
            self.show_osd("flip", f"Horizontal Flip: {'On' if self._flip_h else 'Off'}")
        else:
            self._flip_v = not self._flip_v
            self.show_osd("flip", f"Vertical Flip: {'On' if self._flip_v else 'Off'}")
        self._apply_video_transforms()

    def _set_rotation(self, deg: int):
        self._rotate_deg = int(deg) % 360
        self._apply_video_transforms()
        self.show_osd("rotate_right", f"Rotate: {self._rotate_deg}°")

    def _reset_flip_rotate(self):
        self._flip_h = False
        self._flip_v = False
        self._rotate_deg = 0
        self._apply_video_transforms()
        self.show_osd("flip", "Flip & Rotation Reset")

    def _open_aspect_menu(self):
        menu = QMenu(self)
        h = menu.addAction("Aspect Ratio")
        h.setEnabled(False)
        menu.addSeparator()
        grp = QActionGroup(menu)
        grp.setExclusive(True)
        for label, ratio, keep in ASPECT_PRESETS:
            act = menu.addAction(label)
            act.setCheckable(True)
            act.setChecked(self._aspect_label == label)
            grp.addAction(act)
            act.triggered.connect(lambda _=False, l=label, r=ratio, k=keep: self._set_aspect_ratio(l, r, k))
        pos = self.aspect_btn.mapToGlobal(QPoint(0, -menu.sizeHint().height()))
        menu.exec(pos)

    def _set_aspect_ratio(self, label: str, ratio: str, keep: bool):
        self._aspect_label = label
        if hasattr(self, 'player'):
            try:
                self.player.keepaspect = keep
                self.player.video_aspect_override = ratio
            except Exception as e:
                print(f"Aspect error: {e}")
        short = "Fill" if not keep else label
        self.aspect_btn.setText(f"AR: {short}")
        if label != "Auto":
            self.aspect_btn.setStyleSheet(f"color: {PRIMARY}; border-color: {PRIMARY};")
        else:
            self.aspect_btn.setStyleSheet("")
        self.show_osd("aspect_ratio", f"Aspect Ratio: {label}")

    def _adjust_zoom(self, delta: float):
        if not hasattr(self, 'player') or self.player.idle_active:
            return
        self._zoom = max(-1.0, min(3.0, round(self._zoom + delta, 2)))
        try:
            self.player.video_zoom = self._zoom
        except Exception as e:
            print(f"Zoom error: {e}")
        pct = int(round((2.0 ** self._zoom) * 100))
        self.show_osd("zoom_in", f"Zoom: {pct}%")

    def _reset_zoom(self):
        self._zoom = 0.0
        if hasattr(self, 'player'):
            try:
                self.player.video_zoom = 0.0
            except Exception:
                pass
        self.show_osd("zoom_out_map", "Zoom: 100%")

    def _open_media_inspector(self):
        if not hasattr(self, 'player') or not self._current_file:
            QMessageBox.information(self, "Media Inspector", "Open a video or audio file first to inspect stream details.")
            return
        p = self.player
        fpath = self._current_file
        try:
            fsize = format_bytes(os.path.getsize(fpath))
        except OSError:
            fsize = "Unknown"

        def g(prop, default="—"):
            try:
                val = getattr(p, prop)
                return default if val is None or val == "" else val
            except Exception:
                return default

        vp = g("video_params", {}) or {}
        ap = g("audio_params", {}) or {}
        if not isinstance(vp, dict):
            vp = {}
        if not isinstance(ap, dict):
            ap = {}

        vbit = g("video_bitrate", 0)
        abit = g("audio_bitrate", 0)
        fps = g("estimated_vf_fps", None) or g("container_fps", None)
        fps_str = f"{float(fps):.3f} fps" if isinstance(fps, (int, float)) and fps > 0 else "—"
        chaps = self._get_chapters()

        vbit_str = f"{int(vbit)//1000} kbps" if isinstance(vbit, (int, float)) and vbit > 0 else "—"
        abit_str = f"{int(abit)//1000} kbps" if isinstance(abit, (int, float)) and abit > 0 else "—"
        sr_val = ap.get('samplerate')
        sr_str = f"{sr_val} Hz" if sr_val else "—"

        lines = [
            f"FILE INFORMATION",
            f"  Name        : {os.path.basename(fpath)}",
            f"  Folder      : {os.path.dirname(fpath)}",
            f"  Size        : {fsize}",
            f"  Container   : {g('file_format')}",
            f"  Duration    : {format_time(g('duration', 0))}  ({len(chaps)} chapter(s))",
            "",
            f"VIDEO STREAM",
            f"  Codec       : {g('video_codec')}",
            f"  Resolution  : {vp.get('w', '—')} × {vp.get('h', '—')}",
            f"  Frame Rate  : {fps_str}",
            f"  Bitrate     : {vbit_str}",
            f"  Pixel Fmt   : {vp.get('pixelformat', '—')}",
            f"  Color/HDR   : {vp.get('primaries', '—')} / {vp.get('gamma', '—')} / {vp.get('colormatrix', '—')}",
            f"  HW Decoder  : {g('hwdec_current', 'software')}",
            f"  Zoom / Flip : {int(round((2.0 ** self._zoom) * 100))}%  |  H={self._flip_h} V={self._flip_v} Rot={self._rotate_deg}°",
            "",
            f"AUDIO STREAM",
            f"  Codec       : {g('audio_codec')}",
            f"  Sample Rate : {sr_str}",
            f"  Channels    : {ap.get('channel-count', ap.get('channels', '—'))}",
            f"  Bitrate     : {abit_str}",
            f"  Sync Offset : {format_delay(g('audio_delay', 0.0))}",
        ]
        MediaInspectorDialog(self, "\n".join(lines)).exec()

    # ==============================================================
    # Chapters & Timeline Thumbnail Scrubbing
    # ==============================================================

    def _get_chapters(self) -> list:
        if not hasattr(self, 'player'):
            return []
        try:
            cl = self.player.chapter_list or []
            return cl if isinstance(cl, list) else []
        except Exception:
            return []

    def _jump_to_chapter(self, idx: int):
        chaps = self._get_chapters()
        if not (0 <= idx < len(chaps)):
            return
        try:
            self.player.chapter = idx
            title = (chaps[idx].get('title') or f"Chapter {idx + 1}").strip()
            self.show_osd("bookmark", f"Ch {idx + 1}: {title}")
        except Exception as e:
            print(f"Chapter jump error: {e}")

    def _next_chapter(self):
        chaps = self._get_chapters()
        if not chaps:
            return
        try:
            cur = int(self.player.chapter or 0)
        except Exception:
            cur = 0
        if cur + 1 < len(chaps):
            self._jump_to_chapter(cur + 1)

    def _prev_chapter(self):
        chaps = self._get_chapters()
        if not chaps:
            return
        try:
            cur = int(self.player.chapter or 0)
        except Exception:
            cur = 0
        self._jump_to_chapter(max(0, cur - 1))

    def _on_seek_hover(self, sec: float, global_cursor: QPoint):
        if not self._current_file:
            return
        sec_int = max(0, int(sec))
        is_vid = is_video_file(self._current_file)
        cached = self._thumb_cache.get((self._current_file, sec_int))
        if cached is None and is_vid:
            # Find nearest cached thumbnail within 2 seconds for instant visual continuity
            for d in (-1, 1, -2, 2):
                near = self._thumb_cache.get((self._current_file, sec_int + d))
                if near is not None:
                    cached = near
                    break

        chap_title = self.seek_slider.chapter_at(sec)
        self._thumb_popup.update_preview(format_time(sec), chap_title, cached, is_vid)

        pop_w = self._thumb_popup.width()
        pop_h = self._thumb_popup.height()
        slider_top = self.seek_slider.mapToGlobal(QPoint(0, 0)).y()
        x = global_cursor.x() - pop_w // 2
        left_bound = self.mapToGlobal(QPoint(8, 0)).x()
        right_bound = self.mapToGlobal(QPoint(self.width() - pop_w - 8, 0)).x()
        x = max(left_bound, min(right_bound, x))
        y = slider_top - pop_h - 8
        self._thumb_popup.move(x, y)
        self._thumb_popup.show()
        self._thumb_popup.raise_()

        now = time.time()
        if is_vid and (self._current_file, sec_int) not in self._thumb_cache:
            if abs(sec_int - self._last_scrub_sec) >= 1 and (now - self._last_scrub_req) >= 0.08:
                self._last_scrub_sec = sec_int
                self._last_scrub_req = now
                self._thumb_worker.request_frame(self._current_file, sec_int)

    def _on_seek_leave(self):
        self._thumb_popup.hide()

    def _on_thumbnail_ready(self, path: str, sec: int, image: QImage):
        if path != self._current_file:
            return
        pm = QPixmap.fromImage(image)
        if len(self._thumb_cache) > 180:
            self._thumb_cache.clear()
        self._thumb_cache[(path, sec)] = pm
        if self._thumb_popup.isVisible() and abs(sec - self._last_scrub_sec) <= 2:
            chap_title = self.seek_slider.chapter_at(sec)
            self._thumb_popup.update_preview(format_time(sec), chap_title, pm, True)

    # ==============================================================
    # Subtitle settings & external subtitles
    # ==============================================================

    def _load_sub_settings(self) -> dict:
        return {
            'font': self.settings.value("sub/font", DEFAULT_SUB['font'], type=str),
            'size': self.settings.value("sub/size", DEFAULT_SUB['size'], type=int),
            'bold': self.settings.value("sub/bold", DEFAULT_SUB['bold'], type=bool),
            'color': self.settings.value("sub/color", DEFAULT_SUB['color'], type=str),
            'outline_color': self.settings.value("sub/outline_color", DEFAULT_SUB['outline_color'], type=str),
            'outline_size': self.settings.value("sub/outline_size", DEFAULT_SUB['outline_size'], type=float),
        }

    def _apply_subtitle_settings(self, s: dict):
        if not hasattr(self, 'player'):
            return
        try:
            self.player.sub_font = s['font']
            self.player.sub_font_size = int(s['size'])
            self.player.sub_bold = bool(s['bold'])
            self.player.sub_color = f"{s['color']}FF"
            self.player.sub_border_color = f"{s['outline_color']}FF"
            self.player.sub_border_size = float(s['outline_size'])
            for opt, val in (('sub_ass_override', 'yes'), ('sub_border_style', 'outline-and-shadow'), ('sub_shadow_offset', 0)):
                try:
                    setattr(self.player, opt, val)
                except Exception:
                    pass
        except Exception as e:
            print(f"Could not apply subtitle settings: {e}")

    def _save_sub_settings(self, s: dict):
        self.settings.setValue("sub/font", s['font'])
        self.settings.setValue("sub/size", int(s['size']))
        self.settings.setValue("sub/bold", bool(s['bold']))
        self.settings.setValue("sub/color", s['color'])
        self.settings.setValue("sub/outline_color", s['outline_color'])
        self.settings.setValue("sub/outline_size", float(s['outline_size']))

    def _open_subtitle_settings(self):
        dlg = SubtitleSettingsDialog(self, self._load_sub_settings())
        accepted = (dlg.exec() == QDialog.DialogCode.Accepted)
        fonts_added = dlg.fonts_changed()
        if accepted:
            values = dlg.get_values()
            self._save_sub_settings(values)
            self._apply_subtitle_settings(values)
            if fonts_added and self._current_file and hasattr(self, 'player') and not self.player.idle_active:
                try:
                    pos = self.player.time_pos or 0
                except Exception:
                    pos = 0
                self.player.play(self._current_file)
                if pos > 5:
                    self._pending_resume = pos

    def _open_subtitle_file_dialog(self):
        if not hasattr(self, 'player') or self.player.idle_active:
            QMessageBox.information(self, "No Active Media", "Start playing a video first to load external subtitles.")
            return
        path, _ = QFileDialog.getOpenFileName(
            self, "Load Subtitle File", self._last_folder(),
            "Subtitle Files (*.srt *.ass *.ssa *.vtt *.sub *.idx);;All Files (*.*)"
        )
        if path:
            self._add_external_subtitle(path)

    def _add_external_subtitle(self, path: str):
        if hasattr(self, 'player') and os.path.isfile(path) and not self.player.idle_active:
            try:
                self.player.sub_add(path)
                self.show_osd("subtitles", f"Loaded sub: {os.path.basename(path)}")
            except Exception as e:
                print(f"Failed to load subtitle {path}: {e}")

    # ==============================================================
    # About dialog
    # ==============================================================

    def _open_about_dialog(self):
        mpv_ver = "mpv (libmpv)"
        if hasattr(self, 'player'):
            try:
                mpv_ver = self.player.mpv_version or mpv_ver
            except Exception:
                pass
        AboutDialog(self, mpv_ver=mpv_ver).exec()

    # ==============================================================
    # Track helpers & menus
    # ==============================================================

    def _get_tracks(self, kind: str) -> list:
        if not hasattr(self, 'player'):
            return []
        try:
            tl = self.player.track_list or []
        except Exception:
            return []
        return [t for t in tl if t.get('type') == kind]

    def _track_label(self, t: dict) -> str:
        parts = []
        lang = (t.get('lang') or '').strip()
        title = (t.get('title') or '').strip()
        codec = (t.get('codec') or '').strip()
        if title and lang:
            parts.append(f"{title} ({lang})")
        elif title:
            parts.append(title)
        elif lang:
            parts.append(lang)
        if codec:
            parts.append(f"[{codec}]")
        if t.get('external'):
            parts.append("(ext)")
        tid = t.get('id', '?')
        return f"#{tid}  " + "  ".join(parts) if parts else f"#{tid}  Track"

    def _populate_track_group(self, menu: QMenu, tracks: list, current_id, callback):
        group = QActionGroup(menu)
        group.setExclusive(True)
        for t in tracks:
            tid = t.get('id')
            act = menu.addAction(self._track_label(t))
            act.setCheckable(True)
            is_cur = (current_id == tid) or (current_id is None and t.get('selected'))
            act.setChecked(bool(is_cur))
            group.addAction(act)
            act.triggered.connect(lambda _=False, i=tid: callback(i))
        return group

    def _open_audio_menu(self):
        menu = QMenu(self)
        h = menu.addAction("Audio Track")
        h.setEnabled(False)
        menu.addSeparator()
        try:
            cur = self.player.aid
        except Exception:
            cur = None
        tracks = self._get_tracks('audio')
        if not tracks:
            menu.addAction("(no audio tracks)").setEnabled(False)
        else:
            self._populate_track_group(menu, tracks, cur, self._set_audio_track)
        pos = self.audio_btn.mapToGlobal(QPoint(0, -menu.sizeHint().height()))
        menu.exec(pos)

    def _set_audio_track(self, tid):
        if hasattr(self, 'player'):
            try:
                self.player.aid = str(tid)
                self.show_osd("graphic_eq", f"Audio Track #{tid}")
            except Exception as e:
                print(f"set audio track failed: {e}")

    def _cycle_audio(self):
        tracks = self._get_tracks('audio')
        if len(tracks) < 2:
            return
        try:
            cur = self.player.aid
        except Exception:
            cur = None
        ids = [t.get('id') for t in tracks]
        idx = ids.index(cur) if cur in ids else -1
        self._set_audio_track(ids[(idx + 1) % len(ids)])

    def _open_subtitle_menu(self):
        menu = QMenu(self)
        menu.addAction("Subtitles").setEnabled(False)
        menu.addSeparator()
        try:
            cur = self.player.sid
        except Exception:
            cur = None
        tracks = self._get_tracks('sub')
        group = QActionGroup(menu)
        group.setExclusive(True)

        off = menu.addAction("Off")
        off.setCheckable(True)
        off.setChecked(cur == 'no')
        group.addAction(off)
        off.triggered.connect(self._disable_subtitles)

        auto = menu.addAction("Auto")
        auto.setCheckable(True)
        auto.setChecked(cur == 'auto')
        group.addAction(auto)
        auto.triggered.connect(lambda: self._set_subtitle_track('auto'))

        menu.addSeparator()
        if not tracks:
            menu.addAction("(no subtitles found)").setEnabled(False)
        else:
            self._populate_track_group(menu, tracks, cur, self._set_subtitle_track)

        menu.addSeparator()
        menu.addAction("Load Subtitle File…").triggered.connect(self._open_subtitle_file_dialog)
        menu.addAction("Subtitle Settings…").triggered.connect(self._open_subtitle_settings)
        pos = self.sub_btn.mapToGlobal(QPoint(0, -menu.sizeHint().height()))
        menu.exec(pos)

    def _set_subtitle_track(self, tid):
        if hasattr(self, 'player'):
            try:
                self.player.sid = str(tid)
                self.show_osd("subtitles", f"Subtitle: {tid}")
            except Exception as e:
                print(f"set subtitle track failed: {e}")

    def _disable_subtitles(self):
        if hasattr(self, 'player'):
            try:
                self.player.sid = "no"
                self.show_osd("subtitles_off", "Subtitles: Off")
            except Exception as e:
                print(f"disable subtitles failed: {e}")

    def _cycle_subtitle(self):
        if not hasattr(self, 'player'):
            return
        tracks = self._get_tracks('sub')
        if not tracks:
            return
        try:
            cur = self.player.sid
        except Exception:
            cur = None
        ids = [t.get('id') for t in tracks]
        if cur in ('no', None) or cur not in ids:
            self._set_subtitle_track(ids[0])
            return
        idx = ids.index(cur)
        if idx + 1 < len(ids):
            self._set_subtitle_track(ids[idx + 1])
        else:
            self._disable_subtitles()

    # ==============================================================
    # Speed controls
    # ==============================================================

    def _open_speed_menu(self):
        menu = QMenu(self)
        menu.addAction("Playback Speed").setEnabled(False)
        menu.addSeparator()
        group = QActionGroup(menu)
        group.setExclusive(True)
        for s in [0.25, 0.5, 0.75, 1.0, 1.25, 1.5, 1.75, 2.0, 3.0, 4.0]:
            label = "Normal (1×)" if s == 1.0 else format_speed(s)
            act = menu.addAction(label)
            act.setCheckable(True)
            act.setChecked(abs(self._speed - s) < 0.001)
            group.addAction(act)
            act.triggered.connect(lambda _=False, val=s: self._set_speed(val))
        pos = self.speed_btn.mapToGlobal(QPoint(0, -menu.sizeHint().height()))
        menu.exec(pos)

    def _set_speed(self, value: float):
        value = max(0.25, min(4.0, float(value)))
        self._speed = value
        if hasattr(self, 'player'):
            try:
                self.player.speed = value
            except Exception as e:
                print(f"set speed failed: {e}")
        self.speed_btn.setText(format_speed(value))
        self.speed_btn.setStyleSheet(f"color: {PRIMARY}; border-color: {PRIMARY};" if abs(value - 1.0) > 0.001 else "")
        self.settings.setValue("playback/speed", value)
        self.show_osd("speed", f"Speed: {format_speed(value)}")

    def _step_speed(self, delta: float):
        self._set_speed(round(self._speed + delta, 2))

    # ==============================================================
    # Audio Sync
    # ==============================================================

    def _open_audio_sync_dialog(self):
        try:
            cur = float(self.player.audio_delay or 0.0) if hasattr(self, 'player') else 0.0
        except Exception:
            cur = 0.0
        if self._audio_sync_dialog is None:
            self._audio_sync_dialog = AudioSyncDialog(self, cur)
            self._audio_sync_dialog.delay_changed.connect(self._set_audio_delay)
        else:
            self._audio_sync_dialog.set_delay(cur)
        self._audio_sync_dialog.show()
        self._audio_sync_dialog.raise_()
        self._audio_sync_dialog.activateWindow()

    def _set_audio_delay(self, value: float, osd: bool = True):
        value = max(-30.0, min(30.0, round(float(value), 2)))
        if hasattr(self, 'player'):
            try:
                self.player.audio_delay = value
            except Exception as e:
                print(f"set audio_delay failed: {e}")
        self._refresh_sync_badge(value)
        if self._audio_sync_dialog is not None and self._audio_sync_dialog.isVisible():
            self._audio_sync_dialog.set_delay(value)
        if osd:
            self.show_osd("tune", f"Audio Sync: {format_delay(value)}")

    def _adjust_audio_delay(self, delta: float):
        try:
            cur = float(self.player.audio_delay or 0.0) if hasattr(self, 'player') else 0.0
        except Exception:
            cur = 0.0
        self._set_audio_delay(cur + delta, osd=True)

    def _refresh_sync_badge(self, delay_val: float):
        self.sync_btn.setText(f"Sync {format_delay(delay_val)}")
        self.sync_btn.setStyleSheet(f"color: {PRIMARY}; border-color: {PRIMARY};" if abs(delay_val) > 0.001 else "")

    # ==============================================================
    # Right-click context menu
    # ==============================================================

    def _set_cursor_hidden(self, hidden: bool):
        if hidden == self._cursor_hidden:
            return
        if hidden:
            QApplication.setOverrideCursor(Qt.BlankCursor)
            self._cursor_hidden = True
        else:
            while QApplication.overrideCursor() is not None:
                QApplication.restoreOverrideCursor()
            self._cursor_hidden = False

    def _show_workspace_context_menu(self):
        if not hasattr(self, 'player'):
            return
        was_hidden = self._cursor_hidden
        self._set_cursor_hidden(False)
        menu = QMenu(self)
        menu.setCursor(Qt.ArrowCursor)

        open_act = menu.addAction("Open Media…")
        open_act.setShortcut("Ctrl+O")
        open_act.triggered.connect(self._open_file_dialog)

        recent_list = self._load_recent_files()
        recent_menu = menu.addMenu(f"Recent Files ({len(recent_list)})")
        if not recent_list:
            recent_menu.addAction("(no recent files)").setEnabled(False)
        else:
            for path in recent_list:
                act = recent_menu.addAction(os.path.basename(path))
                act.setToolTip(path)
                act.triggered.connect(lambda _=False, p=path: self._open_recent_file(p))
            recent_menu.addSeparator()
            recent_menu.addAction("Clear Recent List").triggered.connect(self._clear_recent_files)

        menu.addSeparator()

        # Tools: Snapshot, Wallpaper, Record, Media Inspector
        snap_menu = menu.addMenu("Capture & Wallpaper")
        snap_menu.addAction("Take Snapshot (with subtitles)  S").triggered.connect(lambda: self._take_snapshot(True))
        snap_menu.addAction("Take Snapshot (video only)").triggered.connect(lambda: self._take_snapshot(False))
        snap_menu.addSeparator()
        snap_menu.addAction("Set Current Frame as Wallpaper").triggered.connect(self._set_as_wallpaper)
        snap_menu.addSeparator()
        rec_lbl = "Stop Recording  (R)" if self._is_recording else "Start Recording (.mkv)  (R)"
        snap_menu.addAction(rec_lbl).triggered.connect(self._toggle_recording)

        menu.addAction("Media Inspector…  (Ctrl+I)").triggered.connect(self._open_media_inspector)

        menu.addSeparator()

        # Video controls: Aspect, Flip/Rotate, Zoom, HDR
        vid_menu = menu.addMenu("Video & Picture")
        ar_menu = vid_menu.addMenu(f"Aspect Ratio ({self._aspect_label})")
        ar_grp = QActionGroup(ar_menu)
        ar_grp.setExclusive(True)
        for label, ratio, keep in ASPECT_PRESETS:
            act = ar_menu.addAction(label)
            act.setCheckable(True)
            act.setChecked(self._aspect_label == label)
            ar_grp.addAction(act)
            act.triggered.connect(lambda _=False, l=label, r=ratio, k=keep: self._set_aspect_ratio(l, r, k))

        fl_menu = vid_menu.addMenu("Flip & Rotate")
        ah = fl_menu.addAction("Flip Horizontal")
        ah.setCheckable(True); ah.setChecked(self._flip_h)
        ah.triggered.connect(lambda: self._toggle_flip('h'))
        av = fl_menu.addAction("Flip Vertical")
        av.setCheckable(True); av.setChecked(self._flip_v)
        av.triggered.connect(lambda: self._toggle_flip('v'))
        fl_menu.addSeparator()
        for deg in (0, 90, 180, 270):
            r_act = fl_menu.addAction(f"Rotate {deg}°" if deg else "Rotation: 0°")
            r_act.setCheckable(True); r_act.setChecked(self._rotate_deg == deg)
            r_act.triggered.connect(lambda _=False, d=deg: self._set_rotation(d))
        fl_menu.addSeparator()
        fl_menu.addAction("Reset Flip & Rotation").triggered.connect(self._reset_flip_rotate)

        z_menu = vid_menu.addMenu(f"Zoom ({int(round((2.0 ** self._zoom) * 100))}%)")
        z_menu.addAction("Zoom In  (Ctrl+Scroll Up)").triggered.connect(lambda: self._adjust_zoom(0.15))
        z_menu.addAction("Zoom Out  (Ctrl+Scroll Down)").triggered.connect(lambda: self._adjust_zoom(-0.15))
        z_menu.addAction("Reset Zoom  (Ctrl+0)").triggered.connect(self._reset_zoom)

        hdr_menu = vid_menu.addMenu("HDR")
        hdr_group = QActionGroup(hdr_menu)
        hdr_group.setExclusive(True)
        for label, val in [("Auto", "auto"), ("On (passthrough)", "on"), ("Off (tone map to SDR)", "off")]:
            act = hdr_menu.addAction(label)
            act.setCheckable(True); act.setChecked(self._hdr_mode == val)
            hdr_group.addAction(act)
            act.triggered.connect(lambda _=False, m=val: self._set_hdr_mode(m))

        # Chapters
        chaps = self._get_chapters()
        chap_menu = menu.addMenu(f"Chapters ({len(chaps)})")
        if not chaps:
            chap_menu.addAction("(no chapters)").setEnabled(False)
        else:
            try:
                cur_ch = int(self.player.chapter or 0)
            except Exception:
                cur_ch = 0
            chap_menu.addAction("Previous Chapter (PgUp)").triggered.connect(self._prev_chapter)
            chap_menu.addAction("Next Chapter (PgDn)").triggered.connect(self._next_chapter)
            chap_menu.addSeparator()
            c_grp = QActionGroup(chap_menu)
            c_grp.setExclusive(True)
            for idx, ch in enumerate(chaps):
                ctitle = (ch.get('title') or f"Chapter {idx + 1}").strip()
                ctime = format_time(ch.get('time', 0))
                act = chap_menu.addAction(f"{idx + 1:02d}.  {ctitle}  ({ctime})")
                act.setCheckable(True); act.setChecked(idx == cur_ch)
                c_grp.addAction(act)
                act.triggered.connect(lambda _=False, i=idx: self._jump_to_chapter(i))

        menu.addSeparator()

        # Audio Sync & Tracks
        sync_menu = menu.addMenu("Audio Sync")
        try:
            cur_delay = float(self.player.audio_delay or 0.0)
        except Exception:
            cur_delay = 0.0
        sync_menu.addAction(f"Current: {format_delay(cur_delay)}").setEnabled(False)
        sync_menu.addAction("Manual Audio Sync… (D)").triggered.connect(self._open_audio_sync_dialog)
        sync_menu.addSeparator()
        for label, delta in [("-1.0s", -1.0), ("-0.5s", -0.5), ("-0.1s", -0.1)]:
            sync_menu.addAction(label).triggered.connect(lambda _=False, d=delta: self._adjust_audio_delay(d))
        sync_menu.addAction("Reset (0.00s)").triggered.connect(lambda: self._set_audio_delay(0.0))
        for label, delta in [("+0.1s", 0.1), ("+0.5s", 0.5), ("+1.0s", 1.0)]:
            sync_menu.addAction(label).triggered.connect(lambda _=False, d=delta: self._adjust_audio_delay(d))

        v_menu = menu.addMenu("Video Track")
        vtracks = self._get_tracks('video')
        cur_vid = getattr(self.player, 'vid', None)
        if not vtracks:
            v_menu.addAction("(no video tracks)").setEnabled(False)
        else:
            self._populate_track_group(v_menu, vtracks, cur_vid, self._set_video_track)
            v_menu.addSeparator()
            v_menu.addAction("Disable video").triggered.connect(lambda: self._set_video_track("no"))

        a_menu = menu.addMenu("Audio Track")
        atracks = self._get_tracks('audio')
        cur_aid = getattr(self.player, 'aid', None)
        if not atracks:
            a_menu.addAction("(no audio tracks)").setEnabled(False)
        else:
            self._populate_track_group(a_menu, atracks, cur_aid, self._set_audio_track)

        s_menu = menu.addMenu("Subtitle Track")
        stracks = self._get_tracks('sub')
        cur_sid = getattr(self.player, 'sid', None)
        s_group = QActionGroup(s_menu); s_group.setExclusive(True)
        for label, target, cb in [("Off", "no", self._disable_subtitles), ("Auto", "auto", lambda: self._set_subtitle_track("auto"))]:
            act = s_menu.addAction(label)
            act.setCheckable(True); act.setChecked(cur_sid == target)
            s_group.addAction(act); act.triggered.connect(cb)
        if stracks:
            s_menu.addSeparator()
            self._populate_track_group(s_menu, stracks, cur_sid, self._set_subtitle_track)
        s_menu.addSeparator()
        s_menu.addAction("Load Subtitle File…").triggered.connect(self._open_subtitle_file_dialog)
        s_menu.addAction("Subtitle Settings…").triggered.connect(self._open_subtitle_settings)

        am_menu = menu.addMenu("Audio Channels")
        cur_mode = getattr(self.player, 'audio_channels', None) or "auto"
        am_group = QActionGroup(am_menu); am_group.setExclusive(True)
        for label, val in [("Auto", "auto"), ("Mono", "mono"), ("Stereo", "stereo"), ("5.1", "5.1"), ("7.1", "7.1")]:
            act = am_menu.addAction(label)
            act.setCheckable(True); act.setChecked(cur_mode == val)
            am_group.addAction(act); act.triggered.connect(lambda _=False, v=val: self._set_audio_mode(v))

        menu.addSeparator()
        pl_menu = menu.addMenu(f"Playlist ({len(self._playlist)} items)")
        pl_menu.addAction("Create Playlist…").triggered.connect(self._open_create_playlist_dialog)
        pl_menu.addAction("Toggle Playlist Panel (L)").triggered.connect(self._toggle_playlist_panel)
        if self._playlist:
            pl_menu.addSeparator()
            pl_menu.addAction("Previous (P)").triggered.connect(self._playlist_prev)
            pl_menu.addAction("Next (N)").triggered.connect(self._playlist_next)

        menu.exec(QCursor.pos())

        if self.isFullScreen():
            self._last_cursor_pos = QCursor.pos()
            dialog_open = (
                QApplication.activeModalWidget() is not None
                or (self._audio_sync_dialog is not None and self._audio_sync_dialog.isVisible())
            )
            if was_hidden and not self._bars_visible and not dialog_open:
                self._last_activity = time.time() - 3.0
                self._set_cursor_hidden(True)
            else:
                self._last_activity = time.time()

    def _set_video_track(self, tid):
        if hasattr(self, 'player'):
            try:
                self.player.vid = str(tid)
            except Exception as e:
                print(f"set video track failed: {e}")

    def _set_audio_mode(self, mode: str):
        if hasattr(self, 'player'):
            try:
                self.player.audio_channels = mode
                self.show_osd("surround_sound", f"Audio: {mode.upper()}")
            except Exception as e:
                print(f"set audio channels failed: {e}")

    # ==============================================================
    # Playlist creation, persistence, M3U, and navigation
    # ==============================================================

    def _toggle_playlist_panel(self):
        if self.isFullScreen():
            self._exit_fullscreen()
            self._playlist_open = True
        else:
            self._playlist_open = not self._playlist_open
        self.playlist_toggle_btn.setStyleSheet(
            f"color: {PRIMARY}; background: {SURFACE_HI};" if self._playlist_open else ""
        )
        self._layout_children()

    def _list_saved_playlists(self) -> list:
        results = []
        pdir = playlists_dir()
        for fn in sorted(os.listdir(pdir)):
            if not fn.lower().endswith('.json'):
                continue
            slug = os.path.splitext(fn)[0]
            try:
                with open(os.path.join(pdir, fn), 'r', encoding='utf-8') as f:
                    data = json.load(f)
                name = data.get('name') or slug
                items = [p for p in data.get('items', []) if isinstance(p, str)]
                results.append((slug, name, len(items)))
            except Exception:
                pass
        return results

    def _refresh_saved_playlists_ui(self):
        self.playlist_panel.set_saved_playlists(self._list_saved_playlists(), self._active_saved_slug)

    def _save_named_playlist(self, name: str, paths: list) -> str:
        slug = safe_slug(name)
        fpath = os.path.join(playlists_dir(), f"{slug}.json")
        with open(fpath, 'w', encoding='utf-8') as f:
            json.dump({"name": name, "items": paths, "updated": int(time.time())}, f, indent=2)
        return slug

    def _open_create_playlist_dialog(self):
        dlg = CreatePlaylistDialog(self, initial_paths=self._playlist if self._playlist else None)
        if dlg.exec() == QDialog.DialogCode.Accepted:
            name, paths = dlg.result_data()
            slug = self._save_named_playlist(name, paths)
            self._active_saved_slug = slug
            self._load_files(paths, keep_saved_slug=True)
            self._refresh_saved_playlists_ui()
            if not self._playlist_open:
                self._toggle_playlist_panel()

    def _load_saved_playlist(self, slug: str):
        fpath = os.path.join(playlists_dir(), f"{slug}.json")
        if not os.path.isfile(fpath):
            return
        try:
            with open(fpath, 'r', encoding='utf-8') as f:
                data = json.load(f)
            paths = [p for p in data.get('items', []) if os.path.isfile(p)]
        except Exception as e:
            print(f"Failed to read saved playlist: {e}")
            return
        if not paths:
            QMessageBox.information(self, "Missing Files", "None of the files in this saved playlist exist on disk anymore.")
            return
        self._active_saved_slug = slug
        self._load_files(paths, keep_saved_slug=True)
        self._refresh_saved_playlists_ui()

    def _delete_saved_playlist(self, slug: str):
        fpath = os.path.join(playlists_dir(), f"{slug}.json")
        if os.path.isfile(fpath):
            try:
                os.remove(fpath)
            except Exception as e:
                print(f"Delete playlist error: {e}")
        if self._active_saved_slug == slug:
            self._active_saved_slug = ""
        self._refresh_saved_playlists_ui()

    def _playlist_add_files_dialog(self):
        ext_glob = " ".join(f"*{e}" for e in sorted(MEDIA_EXTS))
        files, _ = QFileDialog.getOpenFileNames(
            self, "Add Files to Playlist", self._last_folder(),
            f"Media Files ({ext_glob});;All Files (*.*)"
        )
        if files:
            self._append_to_playlist(files)

    def _playlist_add_folder_dialog(self):
        folder = QFileDialog.getExistingDirectory(self, "Add Folder to Playlist", self._last_folder())
        if folder:
            found = scan_media_folder(folder)
            if found:
                self._append_to_playlist(found)

    def _append_to_playlist(self, paths: list):
        valid = [p for p in paths if os.path.isfile(p)]
        if not valid:
            return
        was_empty = not self._playlist
        self._playlist.extend(valid)
        self._sync_playlist_ui()
        if was_empty:
            self._playlist_play_index(0)

    def _import_m3u_dialog(self):
        path, _ = QFileDialog.getOpenFileName(
            self, "Import M3U Playlist", self._last_folder(),
            "M3U Playlists (*.m3u *.m3u8);;All Files (*.*)"
        )
        if path:
            self._load_m3u_file(path)

    def _load_m3u_file(self, path: str):
        base = os.path.dirname(os.path.abspath(path))
        items = []
        try:
            with open(path, 'r', encoding='utf-8', errors='ignore') as f:
                for raw in f:
                    line = raw.strip()
                    if not line or line.startswith('#'):
                        continue
                    cand = line if os.path.isabs(line) else os.path.normpath(os.path.join(base, line))
                    if os.path.isfile(cand):
                        items.append(cand)
        except Exception as e:
            QMessageBox.warning(self, "Playlist Error", f"Could not read playlist:\n{e}")
            return
        if not items:
            QMessageBox.information(self, "Empty Playlist", "No playable local files found in that .m3u file.")
            return
        self._load_files(items)
        if not self._playlist_open:
            self._toggle_playlist_panel()

    def _export_m3u_dialog(self):
        if not self._playlist:
            QMessageBox.information(self, "Empty Queue", "Add files to the playlist before exporting.")
            return
        dest, _ = QFileDialog.getSaveFileName(
            self, "Save Playlist as M3U", os.path.join(self._last_folder() or "", "playlist.m3u8"),
            "M3U8 Playlist (*.m3u8);;M3U Playlist (*.m3u)"
        )
        if not dest:
            return
        try:
            with open(dest, 'w', encoding='utf-8') as f:
                f.write("#EXTM3U\n")
                for p in self._playlist:
                    f.write(f"#EXTINF:-1,{os.path.basename(p)}\n{p}\n")
        except Exception as e:
            QMessageBox.warning(self, "Export Error", f"Could not write playlist:\n{e}")

    def _clear_playlist(self):
        self._playlist = []
        self._playlist_index = -1
        self._active_saved_slug = ""
        self._sync_playlist_ui()
        self._refresh_saved_playlists_ui()

    def _on_playlist_reordered(self, new_paths: list):
        cur_path = self._playlist[self._playlist_index] if 0 <= self._playlist_index < len(self._playlist) else None
        self._playlist = new_paths
        if cur_path and cur_path in new_paths:
            self._playlist_index = new_paths.index(cur_path)
        self._sync_playlist_ui()

    def _remove_playlist_index(self, idx: int):
        if not (0 <= idx < len(self._playlist)):
            return
        removing_current = (idx == self._playlist_index)
        self._playlist.pop(idx)
        if not self._playlist:
            self._playlist_index = -1
            self._sync_playlist_ui()
            self._stop()
            return
        if idx < self._playlist_index:
            self._playlist_index -= 1
        elif removing_current:
            self._playlist_index = min(idx, len(self._playlist) - 1)
            self._load_file(self._playlist[self._playlist_index])
        self._sync_playlist_ui()

    def _cycle_repeat_mode(self):
        self._repeat_mode = REPEAT_MODES[(REPEAT_MODES.index(self._repeat_mode) + 1) % len(REPEAT_MODES)]
        self.settings.setValue("playlist/repeat", self._repeat_mode)
        self.playlist_panel.update_modes(self._repeat_mode, self._shuffle)
        self.show_osd("repeat", f"Repeat: {self._repeat_mode.capitalize()}")

    def _toggle_shuffle(self):
        self._shuffle = not self._shuffle
        self.settings.setValue("playlist/shuffle", self._shuffle)
        self.playlist_panel.update_modes(self._repeat_mode, self._shuffle)
        self.show_osd("shuffle", f"Shuffle: {'On' if self._shuffle else 'Off'}")

    def _sync_playlist_ui(self):
        self.playlist_panel.set_tracks(self._playlist, self._playlist_index)
        self._update_playlist_nav_buttons()

    def _playlist_next(self, auto_eof: bool = False):
        if not self._playlist:
            return
        if auto_eof and self._repeat_mode == 'one':
            self._playlist_play_index(self._playlist_index)
            return
        if self._shuffle and len(self._playlist) > 1:
            choices = [i for i in range(len(self._playlist)) if i != self._playlist_index]
            self._playlist_play_index(random.choice(choices))
            return
        next_idx = self._playlist_index + 1
        if next_idx >= len(self._playlist):
            if auto_eof and self._repeat_mode != 'all':
                return
            next_idx = 0
        self._playlist_play_index(next_idx)

    def _playlist_prev(self):
        if not self._playlist:
            return
        self._playlist_play_index((self._playlist_index - 1) % len(self._playlist))

    def _playlist_play_index(self, idx: int):
        if 0 <= idx < len(self._playlist):
            self._playlist_index = idx
            self._load_file(self._playlist[idx])
            self._sync_playlist_ui()

    # ==============================================================
    # File loading & drop handling
    # ==============================================================

    def _open_file_dialog(self):
        ext_glob = " ".join(f"*{e}" for e in sorted(MEDIA_EXTS))
        files, _ = QFileDialog.getOpenFileNames(
            self, "Open Media", self._last_folder(),
            f"Media Files ({ext_glob});;Playlists (*.m3u *.m3u8);;All Files (*.*)"
        )
        if files:
            self._remember_folder(files[0])
            self._handle_dropped_paths(files)

    def _open_folder_dialog(self):
        folder = QFileDialog.getExistingDirectory(self, "Open Media Folder", self._last_folder())
        if folder:
            found = scan_media_folder(folder)
            if found:
                self._remember_folder(found[0])
                self._load_files(found)
            else:
                QMessageBox.information(self, "Empty Folder", "No supported video or audio files found in that folder.")

    def _handle_dropped_paths(self, paths: list):
        m3u_files = [p for p in paths if os.path.isfile(p) and os.path.splitext(p)[1].lower() in ('.m3u', '.m3u8')]
        if m3u_files:
            self._load_m3u_file(m3u_files[0])
            return
        media, subs = expand_dropped_paths(paths)
        if media:
            self._remember_folder(media[0])
            self._load_files(media)
        if subs and hasattr(self, 'player') and not self.player.idle_active:
            for s in subs:
                self._add_external_subtitle(s)

    def _load_files(self, paths: list, keep_saved_slug: bool = False):
        valid = [p for p in paths if os.path.isfile(p)]
        if not valid:
            return
        if not keep_saved_slug:
            self._active_saved_slug = ""
            self._refresh_saved_playlists_ui()
        self._playlist = valid
        self._playlist_index = 0
        self._sync_playlist_ui()
        self._load_file(valid[0])

    def _handle_startup_files(self, paths: list):
        def _play_when_ready():
            if hasattr(self, 'player'):
                self._handle_dropped_paths(paths)
            else:
                QTimer.singleShot(100, _play_when_ready)
        QTimer.singleShot(150, _play_when_ready)

    def _load_file(self, path: str):
        if not hasattr(self, 'player'):
            return
        if self._is_recording:
            self._stop_recording(show_toast=True)
        if self._current_file and self._current_file != path:
            self._save_current_position()

        self._remember_folder(path)
        self._add_recent_file(path)

        resume = self._get_resume_position(path)
        self._pending_resume = resume
        self._current_file = path
        self._chapters_signature = None
        self.seek_slider.set_chapters([])
        self._thumb_cache.clear()
        self._last_scrub_sec = -1
        self._thumb_worker.set_media(path)

        self.player.play(path)

        name = os.path.basename(path)
        self.setWindowTitle(f"Chalchitra — {name}")
        self.title_bar.set_title(f"Chalchitra — {name}")
        self._set_controls_enabled(True)
        self.show_welcome(False)
        self._sync_playlist_ui()

    # ==============================================================
    # Maximize / restore & playback actions
    # ==============================================================

    def _toggle_maximize(self):
        if self._is_maximized:
            self._restore_from_max()
        else:
            self._normal_geometry = self.geometry()
            self.showMaximized()
            self._is_maximized = True
            self.title_bar.set_maximized(True)
            self._size_grip.setVisible(False)

    def _restore_from_max(self):
        self.showNormal()
        if self._normal_geometry:
            self.setGeometry(self._normal_geometry)
        self._is_maximized = False
        self.title_bar.set_maximized(False)
        if not self.isFullScreen():
            self._size_grip.setVisible(True)

    def _toggle_pause(self):
        if not hasattr(self, 'player'):
            return
        if self._current_file and self.player.idle_active:
            self._load_file(self._current_file)
            return
        new_pause = not self.player.pause
        self.player.pause = new_pause
        self.show_osd("pause" if new_pause else "play_arrow", "Paused" if new_pause else "Playing")

    def _stop(self):
        if self._is_recording:
            self._stop_recording(show_toast=True)
        self._save_current_position()
        self._thumb_worker.set_media(None)
        self._thumb_popup.hide()
        self._chapters_signature = None
        self.seek_slider.set_chapters([])
        if hasattr(self, 'player'):
            try:
                self.player.stop()
            except Exception:
                pass
        self.seek_slider.blockSignals(True)
        self.seek_slider.setValue(0)
        self.seek_slider.blockSignals(False)
        self.current_time.setText("0:00")
        self.total_time.setText("0:00")
        self.play_btn.setText(self.icon("play_arrow", "▶"))
        self.title_bar.set_title("Chalchitra")
        self.setWindowTitle(f"Chalchitra v{APP_VERSION}")
        self.show_welcome(True)

    # ==============================================================
    # Fullscreen & auto-hide
    # ==============================================================

    def _toggle_fullscreen(self):
        if self.isFullScreen():
            self._exit_fullscreen()
        else:
            self._enter_fullscreen()

    def _enter_fullscreen(self):
        self.showFullScreen()
        self._size_grip.setVisible(False)
        self._bars_visible = True
        self._layout_children()
        self._last_cursor_pos = QCursor.pos()
        self._last_activity = time.time()
        self._last_toggle_time = time.time()
        self._cursor_timer.start()

    def _exit_fullscreen(self):
        self._cursor_timer.stop()
        self._set_cursor_hidden(False)
        self.showNormal()
        self._bars_visible = True
        self._layout_children()
        if not self._is_maximized:
            self._size_grip.setVisible(True)

    def _set_bars_visible(self, visible: bool, animate: bool = True):
        w = self.width()
        h = self.height()
        t_end = QRect(0, 0, w, TITLE_H) if visible else QRect(0, -TITLE_H, w, TITLE_H)
        c_end = QRect(0, h - CONTROL_H, w, CONTROL_H) if visible else QRect(0, h, w, CONTROL_H)

        if not animate:
            self._anim_title.stop(); self._anim_control.stop()
            self.title_bar.setGeometry(t_end)
            self.control_bar.setGeometry(c_end)
            self._bars_visible = visible
            return

        self._anim_title.stop()
        self._anim_title.setStartValue(self.title_bar.geometry())
        self._anim_title.setEndValue(t_end)
        self._anim_title.start()

        self._anim_control.stop()
        self._anim_control.setStartValue(self.control_bar.geometry())
        self._anim_control.setEndValue(c_end)
        self._anim_control.start()

        self._bars_visible = visible

        if self.isFullScreen():
            if visible:
                self._set_cursor_hidden(False)
            else:
                self._set_cursor_hidden(True)
                self._thumb_popup.hide()

    def _after_title_anim(self):
        self.title_bar.update()
        self.update()

    def _after_control_anim(self):
        self.control_bar.update()
        self.update()

    def _check_cursor_fullscreen(self):
        if not self.isFullScreen():
            self._cursor_timer.stop()
            return
        if QApplication.activePopupWidget() is not None or QApplication.activeModalWidget() is not None:
            self._last_activity = time.time()
            return

        now = time.time()
        cursor = QCursor.pos()
        if cursor != self._last_cursor_pos:
            self._last_cursor_pos = cursor
            self._last_activity = now
        local = self.mapFromGlobal(cursor)
        w, h = self.width(), self.height()
        in_window = 0 <= local.x() < w and 0 <= local.y() < h
        in_bottom = in_window and local.y() >= h - (CONTROL_H + 24)
        in_top = in_window and local.y() <= (TITLE_H + 20)
        want_visible = in_top or in_bottom
        if want_visible:
            self._last_activity = now
        should_show = want_visible or ((now - self._last_activity) < 2.2)
        if should_show != self._bars_visible and (now - self._last_toggle_time) > 0.25:
            self._last_toggle_time = now
            self._set_bars_visible(should_show, animate=True)

    def _handle_escape(self):
        if self.isFullScreen():
            self._exit_fullscreen()

    # ==============================================================
    # Seek, volume & UI update
    # ==============================================================

    def _toggle_remaining_time(self):
        self._remaining_time_mode = not self._remaining_time_mode
        self.settings.setValue("ui/remaining_time", self._remaining_time_mode)

    def _seek(self, sec: float):
        if hasattr(self, 'player') and not self.player.idle_active:
            try:
                self.player.seek(sec, 'relative')
                pos = max(0, (self.player.time_pos or 0) + sec)
                icon = "forward_10" if sec > 0 else "replay_10"
                self.show_osd(icon, f"Seek {'+' if sec > 0 else ''}{int(sec)}s ({format_time(pos)})")
            except Exception:
                pass

    def _toggle_mute(self):
        if hasattr(self, 'player'):
            new_mute = not self.player.mute
            self.player.mute = new_mute
            self.show_osd("volume_off" if new_mute else "volume_up", "Muted" if new_mute else f"Volume: {self.volume_slider.value()}%")

    def _adjust_volume(self, delta: int):
        new_v = max(0, min(150, self.volume_slider.value() + delta))
        self.volume_slider.setValue(new_v)
        self.show_osd("volume_up" if new_v > 0 else "volume_off", f"Volume: {new_v}%")

    def _on_volume_changed(self, slider_val: int):
        self.vol_label.setText(f"{int(slider_val)}%")
        if hasattr(self, 'player'):
            try:
                self.player.volume = slider_to_mpv_volume(slider_val)
            except Exception:
                pass
        self.settings.setValue("playback/volume", int(slider_val))

    def _on_seek_released(self):
        if not hasattr(self, 'player') or self.player.idle_active:
            return
        dur = self.player.duration or 0
        if dur > 0:
            self.player.seek((self.seek_slider.value() / 1000.0) * dur, 'absolute')
            self._save_current_position()

    def _on_seek_moved(self, v: int):
        if not hasattr(self, 'player'):
            return
        dur = self.player.duration or 0
        if dur > 0:
            self.current_time.setText(format_time((v / 1000.0) * dur))

    def _update_ui(self):
        if not hasattr(self, 'player'):
            return
        try:
            if self._pending_resume is not None:
                dur = self.player.duration or 0
                if dur > 0:
                    pos = self._pending_resume
                    self._pending_resume = None
                    if 0 < pos < dur - 5:
                        try:
                            self.player.seek(pos, 'absolute')
                        except Exception as e:
                            print(f"resume seek failed: {e}")

            if self._pending_eof_clear:
                self._pending_eof_clear = False
                if self._is_recording:
                    self._stop_recording(show_toast=True)
                if self._current_file:
                    self._clear_resume_position(self._current_file)
                dur = self.player.duration or 0
                self.seek_slider.blockSignals(True)
                self.seek_slider.setValue(1000)
                self.seek_slider.blockSignals(False)
                if dur > 0:
                    self.current_time.setText(format_time(dur))
                has_next = len(self._playlist) > 1 and (
                    self._repeat_mode in ('all', 'one')
                    or self._shuffle
                    or (self._playlist_index + 1 < len(self._playlist))
                )
                if has_next or (len(self._playlist) == 1 and self._repeat_mode == 'one'):
                    QTimer.singleShot(50, lambda: self._playlist_next(auto_eof=True))
                return

            if self.player.idle_active:
                return

            # Sync chapters to SeekSlider once available
            chaps = self._get_chapters()
            sig = (self._current_file, len(chaps))
            if sig != self._chapters_signature:
                self._chapters_signature = sig
                self.seek_slider.set_chapters(chaps)

            self.play_btn.setText(
                self.icon("play_arrow", "▶") if self.player.pause
                else self.icon("pause", "⏸")
            )
            vol = self.player.volume
            if vol is not None:
                sv = mpv_to_slider_volume(vol)
                if sv != self.volume_slider.value():
                    self.volume_slider.blockSignals(True)
                    self.volume_slider.setValue(sv)
                    self.vol_label.setText(f"{sv}%")
                    self.volume_slider.blockSignals(False)
            self.mute_btn.setText(
                self.icon("volume_off", "🔇") if self.player.mute
                else self.icon("volume_up", "🔊")
            )
            try:
                sid = self.player.sid
                self.sub_btn.setStyleSheet(f"color: {PRIMARY};" if sid not in ('no', None) else "")
            except Exception:
                pass

            try:
                delay = float(self.player.audio_delay or 0.0)
                self._refresh_sync_badge(delay)
            except Exception:
                pass

            if self._is_recording:
                el = int(time.time() - self._rec_start)
                self.rec_btn.setToolTip(f"Recording {format_time(el)} — Click or press R to stop")

            pos = self.player.time_pos or 0
            dur = self.player.duration or 0
            self.current_time.setText(format_time(pos))
            if self._remaining_time_mode and dur > 0:
                self.total_time.setText("-" + format_time(max(0, dur - pos)))
            else:
                self.total_time.setText(format_time(dur))

            if not self.seek_slider.isSliderDown() and dur > 0:
                frac = 1.0 if pos >= dur - 0.5 else (pos / dur)
                self.seek_slider.blockSignals(True)
                self.seek_slider.setValue(int(frac * 1000))
                self.seek_slider.blockSignals(False)

            self._save_counter += 1
            if self._save_counter >= 10:
                self._save_counter = 0
                self._save_current_position()

        except Exception:
            pass

    # ==============================================================
    # Drag & drop & Cleanup
    # ==============================================================

    def dragEnterEvent(self, event):
        if event.mimeData().hasUrls():
            event.acceptProposedAction()

    def dropEvent(self, event):
        paths = [u.toLocalFile() for u in event.mimeData().urls() if u.toLocalFile()]
        if paths:
            self._handle_dropped_paths(paths)

    def closeEvent(self, event):
        if self._is_recording:
            self._stop_recording(show_toast=False)
        self._set_cursor_hidden(False)
        try:
            self._save_window_geometry()
        except Exception as e:
            print(f"Could not save window geometry: {e}")

        self._save_current_position()
        self.settings.setValue("playback/volume", self.volume_slider.value())
        self.settings.setValue("playback/speed", self._speed)
        self.settings.setValue("playback/hdr_mode", self._hdr_mode)
        self.settings.sync()

        self._thumb_popup.close()
        self._osd.close()
        self._thumb_worker.stop()

        if hasattr(self, 'player'):
            try:
                self.player.terminate()
            except Exception:
                pass
        super().closeEvent(event)


# ==================================================================
# Single-Instance IPC Helpers
# ==================================================================

def send_to_existing_instance(paths: list) -> bool:
    sock = QLocalSocket()
    sock.connectToServer(IPC_SERVER_NAME)
    if not sock.waitForConnected(250):
        return False
    payload = json.dumps({"paths": paths}).encode("utf-8")
    sock.write(payload)
    sock.flush()
    sock.waitForBytesWritten(300)
    sock.disconnectFromServer()
    return True


def start_ipc_server(window: ChalchitraWindow) -> QLocalServer:
    QLocalServer.removeServer(IPC_SERVER_NAME)
    server = QLocalServer(window)

    def _on_connection():
        sock = server.nextPendingConnection()
        if not sock:
            return
        if sock.waitForReadyRead(300):
            try:
                raw = bytes(sock.readAll()).decode("utf-8")
                data = json.loads(raw)
                paths = [p for p in data.get("paths", []) if isinstance(p, str)]
                window.receive_ipc_paths(paths)
            except Exception as e:
                print(f"IPC read error: {e}")
        else:
            window.receive_ipc_paths([])
        sock.close()

    server.newConnection.connect(_on_connection)
    if not server.listen(IPC_SERVER_NAME):
        print(f"IPC listen skipped: {server.errorString()}")
    return server


# ==================================================================
# Entry
# ==================================================================

if __name__ == "__main__":
    app = QApplication(sys.argv)

    startup_paths = []
    for arg in sys.argv[1:]:
        clean = arg.strip('"').strip("'")
        if clean and (os.path.isfile(clean) or os.path.isdir(clean)):
            startup_paths.append(clean)

    if send_to_existing_instance(startup_paths):
        sys.exit(0)

    load_fonts()
    icon_available = font_available("Material Symbols Outlined")
    if not icon_available:
        print("Material Symbols not loaded — falling back to symbol icons")

    app.setFont(QFont(pick_font(FONT_UI, "Roboto"), 10))
    app.setStyleSheet(STYLESHEET)

    ico = ensure_icon()
    if ico and os.path.exists(ico):
        app.setWindowIcon(QIcon(ico))

    settings = make_settings()
    window = ChalchitraWindow(icon_available, settings)
    _ipc_server = start_ipc_server(window)
    window.show()

    QTimer.singleShot(0, window._apply_startup_window_state)

    if startup_paths:
        window._handle_startup_files(startup_paths)

    sys.exit(app.exec())
