package io.tech.siose.acme.ecommerce.dealer;

/**
 * A dealer as the access token proves it: {@code code} like {@code DNN-34-0012}, {@code customer}
 * like {@code DNN}. Only {@link DealerResolver} creates these, from a validated token.
 */
public record Dealer(String code, String customer) {}
