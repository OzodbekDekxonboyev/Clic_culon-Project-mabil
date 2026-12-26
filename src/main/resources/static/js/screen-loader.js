(() => {
  const screens = {
    auth: {
      desktop: '/stitch_atto_static_web_frontend/atto_kirish_atto_kirish.html/code.html',
      mobile: '/stitch_atto_static_web_frontend/atto_kirish_mobil_ios_android/code.html'
    },
    passenger: {
      desktop: '/stitch_atto_static_web_frontend/atto_asosiy_kabinet_atto_asosiy.html/code.html',
      mobile: '/stitch_atto_static_web_frontend/atto_asosiy_kabinet_mobil_ios_android/code.html'
    },
    admin: {
      desktop: '/stitch_atto_static_web_frontend/atto_admin_panel_atto_admin_panel.html/code.html',
      mobile: '/stitch_atto_static_web_frontend/atto_admin_panel_mobil_ios_android/code.html'
    }
  };
  const name = document.body.dataset.screen;
  const screen = screens[name];
  const frame = document.getElementById('atto-screen');
  if (!screen || !frame) return;

  frame.addEventListener('load', () => document.dispatchEvent(new CustomEvent('atto:screen-ready', {
    detail: { name, document: frame.contentDocument }
  })));
  frame.src = window.matchMedia('(max-width: 640px)').matches ? screen.mobile : screen.desktop;
})();