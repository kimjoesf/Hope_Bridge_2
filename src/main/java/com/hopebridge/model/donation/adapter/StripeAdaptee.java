package com.hopebridge.model.donation.adapter;

public class StripeAdaptee {
 private static int counter = 1 ;
    String charge(int amount){
        System.out.println("making transaction...");
        counter++;
        return (amount+" was successfully sent ") ;
    }

}