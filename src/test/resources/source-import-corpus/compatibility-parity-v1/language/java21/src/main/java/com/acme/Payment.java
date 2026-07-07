package com.acme;
public sealed interface Payment permits CardPayment, CashPayment {}
final class CardPayment implements Payment {}
final class CashPayment implements Payment {}
