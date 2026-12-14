# FitCheck

FitCheck is a browser-based exercise form checker for squats, curls, and presses. It uses the device camera and MediaPipe Pose.

## Use

The app must be served from an HTTPS website (or localhost) so the browser can grant camera access. It is not an Android APK and cannot be installed by opening the downloaded source files.

After GitHub Pages is enabled and the site is deployed, open the Pages URL on your phone, allow camera access, and tap **Mulai Kamera**. An internet connection is required to load MediaPipe from the CDN.

## Deploy with GitHub Pages

The workflow in `.github/workflows/pages.yml` publishes `index.html` from the `main` branch. In the repository settings, set **Pages → Build and deployment → Source** to **GitHub Actions**. The site deploys after changes are merged to `main`.
