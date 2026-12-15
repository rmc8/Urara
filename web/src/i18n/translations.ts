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
}

export const HOME_COPY: Record<Locale, HomeCopy> = {
  en: {
    metaTitle: 'Urara - Simple yet Powerful Bluesky Client for Android',
    heroTitle1: 'A Bluesky client for Android,',
    heroTitle2: 'shaped to your pace.',
    heroDesc:
      'Urara is an open-source Android client for Bluesky and the AT Protocol. Clean Material 3 UI by default, with opt-in power-user tools tucked neatly into Experimental Settings.',
    ctaGithub: 'GitHub Repository',
    ctaBlog: 'Read the Blog',
    navBlog: 'Blog',
    navPrivacy: 'Privacy',
    cards: [
      {
        title: 'OAuth 2.1 + DPoP',
        desc: 'Hardware-backed security',
        body: 'Tokens and DPoP keys are encrypted locally with Android Keystore (AES-GCM), with multi-account switching and dynamic PDS resolution.',
      },
      {
        title: 'Opt-in Power Tools',
        desc: 'Zero clutter by default',
        body: 'Enable Timeline Quick Filters, Zen Mode, 3-column Media Gallery, or the AT-URI Inspector whenever you want them.',
      },
      {
        title: 'Local & Regex Mute',
        desc: 'With 24-hour timed rules',
        body: 'Mute keywords, hashtags (via long-press), or regular expressions locally on your device—permanently or for 24 hours.',
      },
      {
        title: 'Thread Composer',
        desc: 'Auto-split long posts',
        body: 'Compose multi-post threads in one screen, or paste long text and split it into a thread with a single tap.',
      },
    ],
    footerPrivacy: 'Privacy Policy',
  },
  ja: {
    metaTitle: 'Urara - シンプルで多機能な Android 向け Bluesky クライアント',
    heroTitle1: 'あなたのペースで使える、',
    heroTitle2: 'Android 向け Bluesky クライアント。',
    heroDesc:
      'Urara はオープンソース（GPLv3）の Android 向け Bluesky / AT Protocol クライアントです。普段は Material 3 ベースのすっきりした見た目で、必要なときだけ詳細設定からパワーユーザー向け機能をオンにできます。',
    ctaGithub: 'GitHub リポジトリ',
    ctaBlog: 'Blog を読む',
    navBlog: 'Blog',
    navPrivacy: 'プライバシー',
    cards: [
      {
        title: 'OAuth 2.1 + DPoP',
        desc: '端末内 AES-GCM 暗号化',
        body: '認証トークンと DPoP 鍵は Android Keystore で暗号化して保存。マルチアカウント切替や動的な PDS 解決にも対応しています。',
      },
      {
        title: '実験的・拡張機能',
        desc: 'デフォルト OFF で邪魔しない設計',
        body: 'クイックフィルターバー、Zen モード、3列メディアギャラリー、AT-URI インスペクターを必要な人だけ有効化できます。',
      },
      {
        title: 'ローカル・正規表現ミュート',
        desc: '24時間限定ミュート対応',
        body: 'ハッシュタグ長押しや設定画面から、キーワード・正規表現・24時間限定のローカルミュートを登録できます。',
      },
      {
        title: 'スレッド連投 & 自動分割',
        desc: '長文もワンタップでツリー化',
        body: '1画面でスレッド連投を作成でき、300文字を超える長文もワンタップで自動分割して投稿できます。',
      },
    ],
    footerPrivacy: 'プライバシーポリシー',
  },
  de: {
    metaTitle: 'Urara - Schlichter & leistungsstarker Bluesky-Client für Android',
    heroTitle1: 'Ein Bluesky-Client für Android,',
    heroTitle2: 'in deinem Tempo.',
    heroDesc:
      'Urara ist ein Open-Source-Android-Client für Bluesky und das AT Protocol. Aufgeräumtes Material-3-Design mit optionalen Power-User-Funktionen.',
    ctaGithub: 'GitHub-Repository',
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
    footerPrivacy: 'Datenschutz',
  },
  es: {
    metaTitle: 'Urara - Cliente de Bluesky simple y potente para Android',
    heroTitle1: 'Un cliente de Bluesky para Android,',
    heroTitle2: 'a tu propio ritmo.',
    heroDesc:
      'Urara es un cliente de código abierto para Bluesky y AT Protocol en Android. Interfaz Material 3 limpia con herramientas avanzadas opcionales.',
    ctaGithub: 'Repositorio en GitHub',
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
    footerPrivacy: 'Política de privacidad',
  },
  fr: {
    metaTitle: 'Urara - Client Bluesky simple et puissant pour Android',
    heroTitle1: 'Un client Bluesky pour Android,',
    heroTitle2: 'à votre rythme.',
    heroDesc:
      'Urara est un client Android open-source pour Bluesky et AT Protocol. Interface Material 3 épurée avec des outils avancés activables à la demande.',
    ctaGithub: 'Dépôt GitHub',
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
    footerPrivacy: 'Politique de confidentialité',
  },
  ko: {
    metaTitle: 'Urara - 심플하고 강력한 Android용 Bluesky 클라이언트',
    heroTitle1: '내 페이스에 맞춘',
    heroTitle2: 'Android용 Bluesky 클라이언트.',
    heroDesc:
      'Urara는 오픈소스(GPLv3) Android용 Bluesky / AT Protocol 클라이언트입니다. 깔끔한 Material 3 UI에 필요한 고급 기능을 선택적으로 켤 수 있습니다.',
    ctaGithub: 'GitHub 저장소',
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
    footerPrivacy: '개인정보 처리방침',
  },
  pt: {
    metaTitle: 'Urara - Cliente Bluesky simples e poderoso para Android',
    heroTitle1: 'Um cliente Bluesky para Android,',
    heroTitle2: 'no seu ritmo.',
    heroDesc:
      'Urara é um cliente Android de código aberto para Bluesky e AT Protocol. Interface Material 3 limpa com ferramentas avançadas opcionais.',
    ctaGithub: 'Repositório GitHub',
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
    footerPrivacy: 'Política de Privacidade',
  },
};
