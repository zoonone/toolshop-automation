package io.github.zoonone.toolshop.client;

/** 테스트용으로 새로 가입시킨 고객 계정 */
public record Account(String email, String password, String firstName, String lastName, Address address) {

    public record Address(String street, String houseNumber, String city, String state, String country,
                          String postalCode) {
    }
}
