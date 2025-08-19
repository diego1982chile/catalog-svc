package cl.dsoto.model;



public class ImageResponse {

    private String id;
    private String description;
    private ImageUrls urls;

    public static class ImageUrls {
        private String regular;
        private String full;
        private String small;

        // Getters y setters

        public String getRegular() {
            return regular;
        }

        public void setRegular(String regular) {
            this.regular = regular;
        }

        public String getFull() {
            return full;
        }

        public void setFull(String full) {
            this.full = full;
        }

        public String getSmall() {
            return small;
        }

        public void setSmall(String small) {
            this.small = small;
        }
    }

    // Getters y setters

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public ImageUrls getUrls() {
        return urls;
    }

    public void setUrls(ImageUrls urls) {
        this.urls = urls;
    }
}