import router from '@system.router';

// Ecran de passage : ouvrir la liaison des la premiere page peut figer la montre
export default {
    onShow() {
        setTimeout(function () {
            router.replace({ uri: 'pages/lecteur/lecteur' });
        }, 200);
    }
};
