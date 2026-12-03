# Video Downloader

A simple desktop application for downloading videos and playlists.

The application was originally created for downloading videos from YouTube, but it can also work with many other video hosting platforms supported by [yt-dlp](https://github.com/yt-dlp/yt-dlp).

## Screenshot

![Video Downloader](docs/screenshot.png)


## External Tools

The application uses the following external tools:

* `yt-dlp.exe` — video extraction and downloading
* `ffmpeg.exe` — media processing and merging
* `ffprobe.exe` — media information

They are stored in the `tools` directory next to the application.

The application automatically checks for yt-dlp updates on startup.

External tools can also be updated manually without rebuilding the application.

## Supported Platforms

The application is currently intended for Windows.