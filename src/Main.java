void main() {

    // Classe de demonstration
    // Le serveur doit etre lancé separement


    // ByteColl
    try {
        System.out.println("BYTEColl : ");
        ByteCollClient.main(new String[]{"127.0.0.1", "5000", "out/production/tp1/Calc.class", "Calc", "add", "1", "2"});
    } catch (Exception e) {
        throw new RuntimeException(e);
    }

    // ObjectColl
    try {
        System.out.println("OBJECTColl : ");
        ObjectCollClient.main(new String[]{"127.0.0.1", "5000", "Calc", "add", "1", "2"});
    } catch (Exception e) {
        throw new RuntimeException(e);
    }
}
