package com.hopebridge.model.donation.adapter;

public class PayPalAdaptee {
  private static int counter = 1 ;

  boolean makePayment(double amount, String currency){
      System.out.println("making transaction...");
      counter++;
      System.out.println("Transaction succeded, "+amount+" in "+currency+" transimited");
       return true ;
    }

  String getLastTransactionId(){
      return "current transaction TX: "+counter;
    }

}