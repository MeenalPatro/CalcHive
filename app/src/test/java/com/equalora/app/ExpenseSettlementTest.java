package com.equalora.app;

import org.junit.Test;
import java.util.Arrays;
import static org.junit.Assert.*;

public class ExpenseSettlementTest {
    @Test public void fourParticipantsSplitOneThousandExactly(){
        String result=ExpenseSettlement.summarizeCents(Arrays.asList("A","B","C","D"),new long[]{100000,0,0,0});
        assertTrue(result.contains("Participants: 4"));
        assertTrue(result.contains("Total expenses: ₹1,000.00"));
        assertTrue(result.contains("Fair share (average): ₹250.00 each"));
        assertTrue(result.contains("A: ₹250.00"));
        assertTrue(result.contains("B pays A: ₹250.00"));
        assertTrue(result.contains("C pays A: ₹250.00"));
        assertTrue(result.contains("D pays A: ₹250.00"));
    }

    @Test public void screenshotCaseShowsFourParticipantsAndFiveHundredShare(){
        String result=ExpenseSettlement.summarizeCents(Arrays.asList("A","B","C","D"),new long[]{200000,0,0,0});
        assertTrue(result.contains("Participants: 4"));
        assertTrue(result.contains("Total expenses: ₹2,000.00"));
        assertTrue(result.contains("Fair share (average): ₹500.00 each"));
        assertTrue(result.contains("A: ₹500.00"));
        assertTrue(result.contains("D pays A: ₹500.00"));
    }

    @Test public void nineHundredNinetyNineSplitsThreeWaysWithoutRemainder(){
        String result=ExpenseSettlement.summarizeCents(Arrays.asList("A","B","C"),new long[]{99900,0,0});
        assertTrue(result.contains("Total expenses: ₹999.00"));
        assertTrue(result.contains("Fair share (average): ₹333.00 each"));
        assertTrue(result.contains("A: ₹333.00"));
        assertTrue(result.contains("B pays A: ₹333.00"));
        assertTrue(result.contains("C pays A: ₹333.00"));
    }

    @Test public void oneParticipantCanSplitAndAmountsWithRemaindersAllocateEveryCent(){
        String one=ExpenseSettlement.summarizeCents(Arrays.asList("Solo"),new long[]{50000});
        assertTrue(one.contains("Participants: 1"));
        assertTrue(one.contains("Solo: ₹500.00"));
        assertTrue(one.contains("Everyone is settled."));

        String remainder=ExpenseSettlement.summarizeCents(Arrays.asList("A","B","C"),new long[]{1000,0,0});
        assertTrue(remainder.contains("A: ₹3.34"));
        assertTrue(remainder.contains("B: ₹3.33"));
        assertTrue(remainder.contains("C: ₹3.33"));
        assertTrue(remainder.contains("B pays A: ₹3.33"));
        assertTrue(remainder.contains("C pays A: ₹3.33"));
    }

    @Test public void amountParsingRoundsToCentsAndAcceptsRupeeFormatting(){
        assertEquals(100000,ExpenseSettlement.parsePositiveCents("₹1,000.00"));
        assertEquals(100001,ExpenseSettlement.parsePositiveCents("1000.005"));
        assertEquals(1001,ExpenseSettlement.parsePositiveCents("10.01"));
    }

    @Test public void invalidAmountsAndParticipantListsAreRejectedClearly(){
        assertError("", "Enter an expense amount");
        assertError("abc", "valid amount");
        assertError("0", "greater than zero");
        assertError("-5", "negative");
        try{ExpenseSettlement.summarizeCents(Arrays.asList("A","A"),new long[]{100,0});fail("Duplicate names should be rejected");}
        catch(IllegalArgumentException ex){assertTrue(ex.getMessage().contains("unique"));}
        try{ExpenseSettlement.summarizeCents(Arrays.asList(),new long[]{});fail("An empty group should be rejected");}
        catch(IllegalArgumentException ex){assertTrue(ex.getMessage().contains("at least one participant"));}
    }

    private void assertError(String amount,String expected){
        try{ExpenseSettlement.parsePositiveCents(amount);fail("Expected invalid amount: "+amount);}
        catch(IllegalArgumentException ex){assertTrue(ex.getMessage(),ex.getMessage().toLowerCase().contains(expected.toLowerCase()));}
    }
}
