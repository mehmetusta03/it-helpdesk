// IT Help Desk - ortak arayüz davranışları.
// Tarayıcı desteği: güncel Chrome, Edge, Firefox ve Safari (ES5 sözdizimi, polyfill gerekmez).
(function () {
    'use strict';

    // Geri alınamayan işlemler (silme vb.) için onay iste: <form data-confirm="Mesaj">
    document.addEventListener('submit', function (event) {
        var form = event.target;
        var message = form && form.getAttribute ? form.getAttribute('data-confirm') : null;
        if (message && !window.confirm(message)) {
            event.preventDefault();
        }
    });

    // Çift gönderimi önle (ör. yorumun iki kez eklenmesi): gönderilen formun düğmelerini kilitle.
    // Düğmelerde name/value olmadığı için devre dışı bırakmak gönderilen veriyi etkilemez.
    document.addEventListener('submit', function (event) {
        if (event.defaultPrevented) {
            return;
        }
        var buttons = event.target.querySelectorAll('button[type="submit"]');
        Array.prototype.forEach.call(buttons, function (button) {
            button.disabled = true;
            button.classList.add('is-submitting');
        });
    });

    // Safari ve Firefox geri tuşunda sayfayı önbellekten (bfcache) açar; düğmeleri tekrar etkinleştir.
    window.addEventListener('pageshow', function (event) {
        if (!event.persisted) {
            return;
        }
        Array.prototype.forEach.call(document.querySelectorAll('button.is-submitting'), function (button) {
            button.disabled = false;
            button.classList.remove('is-submitting');
        });
    });
})();
