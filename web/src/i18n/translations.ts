export const SUPPORTED_LOCALES = ['en', 'ja', 'de', 'es', 'fr', 'ko', 'pt'] as const;
export type Locale = (typeof SUPPORTED_LOCALES)[number];

export const LOCALE_LABELS: Record<Locale, string> = {
  en: 'English',
  ja: '日本語',
  de: 'Deutsch',
  es: 'Español',
  fr: 'Français',
  ko: '한국어',
  pt: 'Português',
};

export interface HomeCopy {
  metaTitle: string;
  heroTitle1: string;
  heroTitle2: string;
  heroDesc: string;
  ctaGithub: string;
  ctaBlog: string;
  navBlog: string;
  navPrivacy: string;
  cards: { title: string; desc: string; body: string }[];
  footerPrivacy: string;
  supportTitle: string;
  supportDesc: string;
  supportGithubDesc: string;
  supportBmacDesc: string;
  supportOfuseDesc: string;
  supportLink: string;
}

export const HOME_COPY: Record<Locale, HomeCopy> = {
  en: {
    metaTitle: 'Urara - Simple yet Powerful Bluesky Client for Android',
    heroTitle1: 'A Bluesky client for Android,',
    heroTitle2: 'shaped to your pace.',
    heroDesc:
      'An Android Bluesky app that stays simple until you want more. Named after "Urara", the Japanese word for a clear spring sky.',
    ctaGithub: 'Download for Android',
    ctaBlog: 'Read the Blog',
    navBlog: 'Blog',
    navPrivacy: 'Privacy',
    cards: [
      {
        title: 'Safe & Private Sign-In',
        desc: 'Encrypted on your device',
        body: 'Your login details stay encrypted inside your phone. Switch between multiple accounts smoothly whenever you need.',
      },
      {
        title: 'Customise Your Timeline',
        desc: 'Clean by default, flexible when you want',
        body: 'Turn on quick filters, a distraction-free Zen mode that hides counts, or a 3-column photo gallery from Settings.',
      },
      {
        title: 'Flexible Muting',
        desc: 'Including 24-hour mutes',
        body: 'Hide words or hashtags (long-press any tag) right on your device, permanently or for 24 hours.',
      },
      {
        title: 'Easy Thread Posting',
        desc: 'Split long text in one tap',
        body: 'Write connected multi-post threads on one screen, or paste long text and split it automatically.',
      },
    ],
    supportTitle: 'Support Urara',
    supportDesc: 'Urara is developed independently. If it helps you, you can support development through these services.',
    supportGithubDesc: 'Recurring or one-time sponsorship via GitHub.',
    supportBmacDesc: 'Send a one-time tip via Buy Me a Coffee.',
    supportOfuseDesc: 'Support with OFUSE tips and reactions.',
    supportLink: 'Open',
    footerPrivacy: 'Privacy Policy',
  },
  ja: {
    metaTitle: 'Urara - シンプルで多機能なAndroid向けBlueskyクライアント',
    heroTitle1: 'Android向けBlueskyクライアント',
    heroTitle2: '',
    heroDesc:
      '普段はシンプルに、必要なときだけ拡張機能を使えます。晴れやかで穏やかな春の空を意味する「うらら」のように、心地よく使えるアプリを目指しています。',
    ctaGithub: 'Android版をダウンロード',
    ctaBlog: 'Blogを読む',
    navBlog: 'Blog',
    navPrivacy: 'プライバシー',
    cards: [
      {
        title: '安心のセキュリティ',
        desc: '端末内でしっかり暗号化',
        body: 'ログイン情報は端末内の安全な領域に暗号化して保存されます。複数アカウントの切り替えもスムーズです。',
      },
      {
        title: '自分好みにカスタマイズ',
        desc: '普段はシンプル、必要なときだけ拡張',
        body: 'タイムラインの絞り込みバーや、数字を隠して落ち着いて読める「Zenモード」、画像一覧表示などを詳細設定から切り替えられます。',
      },
      {
        title: '見たくない投稿をミュート',
        desc: '24時間だけのミュートにも対応',
        body: '特定のキーワードやハッシュタグ（長押しで登録可能）を端末内で隠せます。ネタバレ対策に「24時間だけミュート」も選べます。',
      },
      {
        title: '長文もかんたんスレッド投稿',
        desc: 'ワンタップで自動分割',
        body: '複数の投稿をつなげて一度に投稿できます。300文字を超える長文もボタンひとつでちょうど良い長さに分けられます。',
      },
    ],
    supportTitle: 'Uraraを応援する',
    supportDesc: 'Uraraは個人で開発しています。役に立ったら、以下のサービスから開発を支援できます。',
    supportGithubDesc: 'GitHubで継続的または一回限りのスポンサーができます。',
    supportBmacDesc: 'Buy Me a Coffeeで一回限りの支援ができます。',
    supportOfuseDesc: 'OFUSEで応援やリアクションを送れます。',
    supportLink: '開く',
    footerPrivacy: 'プライバシーポリシー',
  },
  de: {
    metaTitle: 'Urara - Schlichter & leistungsstarker Bluesky-Client für Android',
    heroTitle1: 'Ein Bluesky-Client für Android,',
    heroTitle2: 'in deinem Tempo.',
    heroDesc:
      'Urara ist ein Open-Source-Android-Client für Bluesky und das AT Protocol. Aufgeräumtes Material-3-Design mit optionalen Power-User-Funktionen.',
    ctaGithub: 'Für Android laden',
    ctaBlog: 'Blog lesen',
    navBlog: 'Blog',
    navPrivacy: 'Datenschutz',
    cards: [
      {
        title: 'OAuth 2.1 + DPoP',
        desc: 'Hardware-gestützte Sicherheit',
        body: 'Token und DPoP-Schlüssel werden lokal per Android Keystore (AES-GCM) verschlüsselt gespeichert.',
      },
      {
        title: 'Optionale Power-Tools',
        desc: 'Standardmäßig aufgeräumt',
        body: 'Aktiviere Schnellfilter, Zen-Modus, 3-spaltige Mediengalerie oder AT-URI-Inspektor nach Bedarf.',
      },
      {
        title: 'Lokales & Regex-Stummschalten',
        desc: 'Inkl. 24-Stunden-Regeln',
        body: 'Stummschalten von Stichwörtern, Hashtags oder regulären Ausdrücken lokal auf deinem Gerät.',
      },
      {
        title: 'Thread-Editor',
        desc: 'Lange Texte automatisch teilen',
        body: 'Erstelle ganze Threads auf einem Bildschirm oder teile lange Texte per Fingertipp auf.',
      },
    ],
    supportTitle: 'Urara unterstützen',
    supportDesc: 'Urara wird unabhängig entwickelt. Wenn es dir hilft, kannst du die Entwicklung über diese Dienste unterstützen.',
    supportGithubDesc: 'Wiederkehrende oder einmalige Unterstützung über GitHub.',
    supportBmacDesc: 'Sende ein einmaliges Trinkgeld über Buy Me a Coffee.',
    supportOfuseDesc: 'Unterstütze mit OFUSE-Trinkgeld und Reaktionen.',
    supportLink: 'Öffnen',
    footerPrivacy: 'Datenschutz',
  },
  es: {
    metaTitle: 'Urara - Cliente de Bluesky simple y potente para Android',
    heroTitle1: 'Un cliente de Bluesky para Android,',
    heroTitle2: 'a tu propio ritmo.',
    heroDesc:
      'Urara es un cliente de código abierto para Bluesky y AT Protocol en Android. Interfaz Material 3 limpia con herramientas avanzadas opcionales.',
    ctaGithub: 'Descargar para Android',
    ctaBlog: 'Leer el Blog',
    navBlog: 'Blog',
    navPrivacy: 'Privacidad',
    cards: [
      {
        title: 'OAuth 2.1 + DPoP',
        desc: 'Seguridad respaldada por hardware',
        body: 'Los tokens y claves DPoP se cifran localmente con Android Keystore (AES-GCM).',
      },
      {
        title: 'Herramientas opcionales',
        desc: 'Sin desorden por defecto',
        body: 'Activa filtros rápidos, modo Zen, galería multimedia de 3 columnas o el inspector AT-URI cuando quieras.',
      },
      {
        title: 'Silenciado local y Regex',
        desc: 'Con reglas de 24 horas',
        body: 'Silencia palabras clave, hashtags o expresiones regulares localmente en tu dispositivo.',
      },
      {
        title: 'Editor de hilos',
        desc: 'División automática de textos',
        body: 'Redacta hilos completos en una pantalla o divide textos largos con un solo toque.',
      },
    ],
    supportTitle: 'Apoyar a Urara',
    supportDesc: 'Urara se desarrolla de forma independiente. Si te resulta útil, puedes apoyar el desarrollo a través de estos servicios.',
    supportGithubDesc: 'Patrocinio recurrente o único a través de GitHub.',
    supportBmacDesc: 'Envía una propina única a través de Buy Me a Coffee.',
    supportOfuseDesc: 'Apoya con propinas y reacciones en OFUSE.',
    supportLink: 'Abrir',
    footerPrivacy: 'Política de privacidad',
  },
  fr: {
    metaTitle: 'Urara - Client Bluesky simple et puissant pour Android',
    heroTitle1: 'Un client Bluesky pour Android,',
    heroTitle2: 'à votre rythme.',
    heroDesc:
      'Urara est un client Android open-source pour Bluesky et AT Protocol. Interface Material 3 épurée avec des outils avancés activables à la demande.',
    ctaGithub: 'Télécharger pour Android',
    ctaBlog: 'Lire le Blog',
    navBlog: 'Blog',
    navPrivacy: 'Confidentialité',
    cards: [
      {
        title: 'OAuth 2.1 + DPoP',
        desc: 'Sécurité matérielle',
        body: 'Les jetons et clés DPoP sont chiffrés localement via Android Keystore (AES-GCM).',
      },
      {
        title: 'Outils avancés optionnels',
        desc: 'Épuré par défaut',
        body: 'Activez les filtres rapides, le mode Zen, la galerie média 3 colonnes ou l’inspecteur AT-URI selon vos besoins.',
      },
      {
        title: 'Masquage local & Regex',
        desc: 'Avec règles de 24 heures',
        body: 'Masquez mots-clés, hashtags ou expressions régulières localement sur votre appareil.',
      },
      {
        title: 'Éditeur de fils',
        desc: 'Découpage automatique',
        body: 'Rédigez des fils complets sur un seul écran ou découpez un long texte en un geste.',
      },
    ],
    supportTitle: 'Soutenir Urara',
    supportDesc: 'Urara est développé de manière indépendante. S’il vous est utile, vous pouvez soutenir le développement via ces services.',
    supportGithubDesc: 'Un parrainage récurrent ou ponctuel via GitHub.',
    supportBmacDesc: 'Envoyez un don unique via Buy Me a Coffee.',
    supportOfuseDesc: 'Soutenez avec des dons et des réactions OFUSE.',
    supportLink: 'Ouvrir',
    footerPrivacy: 'Politique de confidentialité',
  },
  ko: {
    metaTitle: 'Urara - 심플하고 강력한 Android용 Bluesky 클라이언트',
    heroTitle1: '내 페이스에 맞춘',
    heroTitle2: 'Android용 Bluesky 클라이언트.',
    heroDesc:
      'Urara는 오픈소스(GPLv3) Android용 Bluesky / AT Protocol 클라이언트입니다. 깔끔한 Material 3 UI에 필요한 고급 기능을 선택적으로 켤 수 있습니다.',
    ctaGithub: 'Android용 다운로드',
    ctaBlog: 'Blog 읽기',
    navBlog: 'Blog',
    navPrivacy: '개인정보',
    cards: [
      {
        title: 'OAuth 2.1 + DPoP',
        desc: '하드웨어 기반 보안',
        body: '인증 토큰과 DPoP 키는 Android Keystore(AES-GCM)로 기기 내에 암호화 저장됩니다.',
      },
      {
        title: '선택형 고급 기능',
        desc: '기본 상태는 깔끔하게',
        body: '빠른 필터, Zen 모드, 3열 미디어 갤러리, AT-URI 인스펙터를 원할 때만 켤 수 있습니다.',
      },
      {
        title: '로컬 & 정규식 뮤트',
        desc: '24시간 임시 뮤트 지원',
        body: '키워드, 해시태그(길게 누르기), 정규식을 기기 내에서 영구 또는 24시간 동안 뮤트할 수 있습니다.',
      },
      {
        title: '스레드 작성기',
        desc: '장문 자동 분할',
        body: '한 화면에서 여러 스레드를 작성하고 300자 이상의 글도 탭 한 번으로 분할할 수 있습니다.',
      },
    ],
    supportTitle: 'Urara 응원하기',
    supportDesc: 'Urara는 개인이 개발하고 있습니다. 도움이 되었다면 아래 서비스로 개발을 지원할 수 있습니다.',
    supportGithubDesc: 'GitHub에서 정기 또는 일회성 후원을 할 수 있습니다.',
    supportBmacDesc: 'Buy Me a Coffee로 일회성 후원을 보낼 수 있습니다.',
    supportOfuseDesc: 'OFUSE로 후원과 리액션을 보낼 수 있습니다.',
    supportLink: '열기',
    footerPrivacy: '개인정보 처리방침',
  },
  pt: {
    metaTitle: 'Urara - Cliente Bluesky simples e poderoso para Android',
    heroTitle1: 'Um cliente Bluesky para Android,',
    heroTitle2: 'no seu ritmo.',
    heroDesc:
      'Urara é um cliente Android de código aberto para Bluesky e AT Protocol. Interface Material 3 limpa com ferramentas avançadas opcionais.',
    ctaGithub: 'Baixar para Android',
    ctaBlog: 'Ler o Blog',
    navBlog: 'Blog',
    navPrivacy: 'Privacidade',
    cards: [
      {
        title: 'OAuth 2.1 + DPoP',
        desc: 'Segurança em hardware',
        body: 'Tokens e chaves DPoP são criptografados localmente com Android Keystore (AES-GCM).',
      },
      {
        title: 'Ferramentas opcionais',
        desc: 'Limpo por padrão',
        body: 'Ative filtros rápidos, modo Zen, galeria de mídia em 3 colunas ou inspetor AT-URI quando quiser.',
      },
      {
        title: 'Silenciamento local e Regex',
        desc: 'Com regras de 24 horas',
        body: 'Silencie palavras-chave, hashtags ou expressões regulares localmente no seu dispositivo.',
      },
      {
        title: 'Compositor de tópicos',
        desc: 'Divisão automática de textos',
        body: 'Escreva tópicos completos em uma tela ou divida textos longos com um toque.',
      },
    ],
    supportTitle: 'Apoiar o Urara',
    supportDesc: 'O Urara é desenvolvido de forma independente. Se ele ajuda você, você pode apoiar o desenvolvimento por meio destes serviços.',
    supportGithubDesc: 'Patrocínio recorrente ou único pelo GitHub.',
    supportBmacDesc: 'Envie uma gorjeta única pelo Buy Me a Coffee.',
    supportOfuseDesc: 'Apoie com gorjetas e reações no OFUSE.',
    supportLink: 'Abrir',
    footerPrivacy: 'Política de Privacidade',
  },
};

export interface PrivacyCopy {
  title: string;
  updated: string;
  s1Title: string;
  s1Body: string;
  s2Title: string;
  s2Body: string;
  s3Title: string;
  s3BodyPrefix: string;
}

export const PRIVACY_COPY: Record<Locale, PrivacyCopy> = {
  en: {
    title: 'Privacy Policy',
    updated: 'Last updated: 2026-12-15',
    s1Title: '1. Data Collection & Storage',
    s1Body:
      'Urara is an open-source (GPLv3) Bluesky / AT Protocol client. Authentication tokens and DPoP keys are encrypted locally using Android Keystore (AES-GCM) and are never sent to or collected by developer-operated servers. You can remove all locally stored session data at any time by signing out or uninstalling the app.',
    s2Title: '2. Third-Party Services',
    s2Body:
      'The app communicates directly with your chosen AT Protocol PDS and Bluesky AppView. Optional in-app tips are processed securely via Google Play Billing.',
    s3Title: '3. Contact',
    s3BodyPrefix: 'Questions or feedback can be submitted via ',
  },
  ja: {
    title: 'プライバシーポリシー',
    updated: '最終更新日: 2026-12-15',
    s1Title: '1. 収集する情報と保存場所',
    s1Body:
      'Uraraはオープンソース（GPLv3）のBluesky / AT Protocolクライアントです。認証トークンやセッション情報は端末内のAndroid Keystore（AES-GCM）で暗号化して保存され、開発者の外部サーバーへ送信・収集されることはありません。端末内のローカルデータは、アプリ内のサインアウトまたはアンインストールによりいつでも削除できます。',
    s2Title: '2. 外部通信先',
    s2Body:
      '本アプリは、ユーザーが選択したAT Protocol PDSおよびBluesky AppViewとのみ直接通信します。また、アプリ内課金（開発者支援・投げ銭）にはGoogle Play Billingを使用します。',
    s3Title: '3. お問い合わせ',
    s3BodyPrefix: 'ご質問・ご要望は ',
  },
  de: {
    title: 'Datenschutzerklärung',
    updated: 'Zuletzt aktualisiert: 2026-12-15',
    s1Title: '1. Datenerfassung & Speicherung',
    s1Body:
      'Urara ist ein Open-Source-Client (GPLv3). Authentifizierungs-Token werden lokal per Android Keystore (AES-GCM) verschlüsselt gespeichert und niemals an Entwickler-Server gesendet. Lokale Daten können jederzeit durch Abmelden oder Deinstallieren gelöscht werden.',
    s2Title: '2. Drittanbieter',
    s2Body:
      'Die App kommuniziert direkt mit deinem gewählten AT Protocol PDS und Bluesky AppView. Optionale Trinkgelder werden über Google Play Billing abgewickelt.',
    s3Title: '3. Kontakt',
    s3BodyPrefix: 'Fragen oder Feedback bitte über ',
  },
  es: {
    title: 'Política de privacidad',
    updated: 'Última actualización: 2026-12-15',
    s1Title: '1. Recopilación y almacenamiento',
    s1Body:
      'Urara es un cliente de código abierto (GPLv3). Los tokens se cifran localmente con Android Keystore (AES-GCM) y nunca se envían a servidores del desarrollador. Puedes eliminar los datos locales en cualquier momento cerrando sesión o desinstalando la app.',
    s2Title: '2. Servicios de terceros',
    s2Body:
      'La aplicación se comunica directamente con tu PDS de AT Protocol y Bluesky AppView. Las propinas opcionales se procesan mediante Google Play Billing.',
    s3Title: '3. Contacto',
    s3BodyPrefix: 'Para dudas o comentarios, usa ',
  },
  fr: {
    title: 'Politique de confidentialité',
    updated: 'Dernière mise à jour : 2026-12-15',
    s1Title: '1. Collecte et stockage des données',
    s1Body:
      'Urara est un client open-source (GPLv3). Les jetons d’authentification sont chiffrés localement via Android Keystore (AES-GCM) et ne sont jamais envoyés aux serveurs du développeur. Vous pouvez supprimer les données locales à tout moment en vous déconnectant ou en désinstallant l’application.',
    s2Title: '2. Services tiers',
    s2Body:
      'L’application communique directement avec votre PDS AT Protocol et Bluesky AppView. Les pourboires optionnels passent par Google Play Billing.',
    s3Title: '3. Contact',
    s3BodyPrefix: 'Pour toute question, rendez-vous sur ',
  },
  ko: {
    title: '개인정보 처리방침',
    updated: '최종 업데이트: 2026-12-15',
    s1Title: '1. 정보 수집 및 저장',
    s1Body:
      'Urara는 오픈소스(GPLv3) Bluesky / AT Protocol 클라이언트입니다. 인증 토큰은 기기 내 Android Keystore(AES-GCM)로 암호화되어 저장되며 개발자 서버로 전송되지 않습니다. 기기 내 로컬 데이터는 로그아웃하거나 앱을 삭제하여 언제든 삭제할 수 있습니다.',
    s2Title: '2. 외부 서비스',
    s2Body:
      '앱은 사용자가 선택한 AT Protocol PDS 및 Bluesky AppView와만 직접 통신합니다. 선택적 후원 결제는 Google Play Billing으로 처리됩니다.',
    s3Title: '3. 문의',
    s3BodyPrefix: '문의 및 피드백은 ',
  },
  pt: {
    title: 'Política de Privacidade',
    updated: 'Última atualização: 2026-12-15',
    s1Title: '1. Coleta e armazenamento',
    s1Body:
      'Urara é um cliente open-source (GPLv3). Os tokens são criptografados localmente com Android Keystore (AES-GCM) e nunca são enviados a servidores do desenvolvedor. Você pode remover os dados locais a qualquer momento saindo da conta ou desinstalando o app.',
    s2Title: '2. Serviços de terceiros',
    s2Body:
      'O aplicativo se comunica diretamente com o seu PDS AT Protocol e Bluesky AppView. Gorjetas opcionais são processadas via Google Play Billing.',
    s3Title: '3. Contato',
    s3BodyPrefix: 'Dúvidas ou sugestões podem ser enviadas via ',
  },
};
