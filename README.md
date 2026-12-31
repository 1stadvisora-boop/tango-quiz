# たんごクイズ

小学生向けの英単語 4択クイズアプリ(発音つき)。WEEK 21〜25(388〜482)の 95 語を収録。

- 公開ページ: https://1stadvisora-boop.github.io/tango-quiz/
- スマホの Chrome / Safari で開き、「ホーム画面に追加」するとアプリとして使えます(オフライン対応)。

## ファイル
- `index.html` … アプリ本体(単語データもこの中)
- `manifest.webmanifest` / `sw.js` / `icon-*.png` … ホーム画面インストールとオフライン動作用

## 保護者ページ

学習のきろくの集計は https://1stadvisora-boop.github.io/tango-quiz/parent.html で見られます。設定手順は `apps-script/README.md`。

## 保護者アプリ(Android)

`tango-quiz-parent.apk`(https://github.com/1stadvisora-boop/tango-quiz/releases/tag/latest)は保護者ページと同じ集計に加えて、設定した時刻にその日の学習記録を確認し、無ければ「本日の学習記録が確認できません」とプッシュ通知します。
