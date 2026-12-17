package com.equalora.app;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class ExpenseSettlement {
    private ExpenseSettlement() {}
    public static String summarize(List<String> people,double[] paid){
        if(paid==null)throw new IllegalArgumentException("Enter each participant's expense total.");
        long[] cents=new long[paid.length];
        for(int i=0;i<paid.length;i++){
            if(!Double.isFinite(paid[i])||paid[i]<0)throw new IllegalArgumentException("Expenses must be finite and non-negative.");
            cents[i]=toCents(BigDecimal.valueOf(paid[i]));
        }
        return summarizeCents(people,cents);
    }

    static long parseCents(String amount){
        if(amount==null||amount.trim().isEmpty())throw new IllegalArgumentException("Enter an expense amount greater than zero.");
        String normalized=amount.trim().replace("₹","").replace(",","").trim();
        try{return toCents(new BigDecimal(normalized));}
        catch(NumberFormatException ex){throw new IllegalArgumentException("Enter a valid amount, such as 125.50.");}
    }

    static long parsePositiveCents(String amount){
        long cents=parseCents(amount);
        if(cents<=0)throw new IllegalArgumentException("Expense amount must be greater than zero.");
        return cents;
    }

    static long toCents(BigDecimal amount){
        if(amount==null)throw new IllegalArgumentException("Enter a valid expense amount.");
        if(amount.signum()<0)throw new IllegalArgumentException("Expense amounts cannot be negative.");
        try{return amount.setScale(2,RoundingMode.HALF_UP).movePointRight(2).longValueExact();}
        catch(ArithmeticException ex){throw new IllegalArgumentException("Expense amount is too large to split safely.");}
    }

    static String formatCents(long cents){
        DecimalFormat format=new DecimalFormat("#,##0.00",DecimalFormatSymbols.getInstance(Locale.getDefault()));
        format.setRoundingMode(RoundingMode.UNNECESSARY);
        return "₹"+format.format(BigDecimal.valueOf(cents,2));
    }

    static String summarizeCents(List<String> people,long[] paidCents){
        if(people==null||paidCents==null||people.isEmpty()||paidCents.length!=people.size())
            throw new IllegalArgumentException("Add at least one participant.");
        for(int i=0;i<people.size();i++){
            String name=people.get(i);
            if(name==null||name.trim().isEmpty())throw new IllegalArgumentException("Participant names cannot be empty.");
            for(int j=0;j<i;j++)if(name.equalsIgnoreCase(people.get(j)))throw new IllegalArgumentException("Participant names must be unique.");
        }

        long totalCents=0;
        for(long cents:paidCents){
            if(cents<0)throw new IllegalArgumentException("Expenses must be non-negative.");
            try{totalCents=Math.addExact(totalCents,cents);}
            catch(ArithmeticException ex){throw new IllegalArgumentException("Total expenses are too large to split safely.");}
        }

        int count=people.size();
        long baseShare=totalCents/count,remainder=totalCents%count;
        long[] shareCents=new long[count],net=new long[count];
        StringBuilder out=new StringBuilder("Participants: ").append(count)
                .append("\nTotal expenses: ").append(formatCents(totalCents))
                .append("\nFair share (average): ")
                .append(formatAverage(totalCents,count)).append(" each\nAllocated shares:");
        List<Integer> debtors=new ArrayList<>(),creditors=new ArrayList<>();
        for(int i=0;i<count;i++){
            shareCents[i]=baseShare+(i<remainder?1:0);
            net[i]=paidCents[i]-shareCents[i];
            out.append("\n").append(people.get(i)).append(": ").append(formatCents(shareCents[i]));
            if(net[i]<0)debtors.add(i);else if(net[i]>0)creditors.add(i);
        }
        out.append("\nSettlements:");
        int debtor=0,creditor=0;
        while(debtor<debtors.size()&&creditor<creditors.size()){
            int di=debtors.get(debtor),ci=creditors.get(creditor);
            long transfer=Math.min(-net[di],net[ci]);
            out.append("\n").append(people.get(di)).append(" pays ").append(people.get(ci)).append(": ").append(formatCents(transfer));
            net[di]+=transfer;net[ci]-=transfer;
            if(net[di]==0)debtor++;
            if(net[ci]==0)creditor++;
        }
        if(debtors.isEmpty()&&creditors.isEmpty())out.append("\nEveryone is settled.");
        return out.toString();
    }

    private static String formatAverage(long totalCents,int count){
        BigDecimal average=BigDecimal.valueOf(totalCents,2).divide(BigDecimal.valueOf(count),2,RoundingMode.HALF_UP);
        DecimalFormat format=new DecimalFormat("#,##0.00",DecimalFormatSymbols.getInstance(Locale.getDefault()));
        return "₹"+format.format(average);
    }
}
