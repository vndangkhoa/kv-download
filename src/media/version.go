package media

import (
	"encoding/json"
	"net/http"
	"os"
	"strings"
)

const DefaultAppVersion = "1.0.56"

// AppVersionInfo describes the latest Android client release metadata served to mobile clients.
type AppVersionInfo struct {
	Version        string `json:"version"`
	ApkURL         string `json:"apkUrl"`
	LatestApkURL   string `json:"latestApkUrl"`
	ReleasePageURL string `json:"releasePageUrl"`
	Notes          string `json:"notes"`
}

// GetAppVersion returns the running release version from APP_VERSION (trimmed of a leading v)
// or DefaultAppVersion when unset.
func GetAppVersion() string {
	v := strings.TrimSpace(os.Getenv("APP_VERSION"))
	v = strings.TrimPrefix(strings.TrimPrefix(v, "v"), "V")
	if v == "" || strings.EqualFold(v, "latest") {
		return DefaultAppVersion
	}
	return v
}

// AppVersionHandler responds with GET /api/app/version for Android in-app update checks.
func AppVersionHandler(w http.ResponseWriter, r *http.Request) {
	ver := GetAppVersion()
	info := AppVersionInfo{
		Version:        ver,
		ApkURL:         "https://syno.vndns.net/kvdownload-v" + ver + ".apk",
		LatestApkURL:   "https://syno.vndns.net/kvdownload-release.apk",
		ReleasePageURL: "https://syno.vndns.net/package/kvdownload",
		Notes:          "Apple HIG Liquid Glass Self-Hosted Webapp & PWA redesign for Mobile, Foldable, Tablet & Desktop (adaptive BottomTabBar/Rail/CollapsibleSidebar, Tabletop & Two-Pane Sniffer, Photo Lightbox, Share Target & Offline App Shell), plus v1.0.55 Android Apple HIG redesign.",
	}
	w.Header().Set("Content-Type", "application/json")
	_ = json.NewEncoder(w).Encode(info)
}
