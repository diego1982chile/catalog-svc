// scroll-handler.js


document.addEventListener("DOMContentLoaded", function() {
    var self = document.getElementById("infinite-scroller");
    if (self) {
        self.addEventListener("scroll", function() {
            var offset = self.scrollTop + self.clientHeight;
            console.log('offset = ' + offset);
            console.log('self.scrollHeight = ' + self.scrollHeight);
            if (offset >= self.scrollHeight - 10) {
                console.log('Invoking loadMoreProducts on server.');
                self.$server.loadMoreProducts();
            }
        });
    } else {
        console.error('Element with id "cards-grid" not found.');
    }
});



/*
document.addEventListener('DOMContentLoaded', function() {
    window.addEventListener('scroll', function() {
        console.log('scroll...');
        if (window.innerHeight + window.scrollY >= document.body.offsetHeight) {
            console.log('Alcanzado el final de la página');
            window.loadMoreProducts();
        }
    });
});
*/

