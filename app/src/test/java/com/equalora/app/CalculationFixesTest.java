package com.equalora.app;

import org.junit.Test;
import java.util.List;
import static org.junit.Assert.*;

public class CalculationFixesTest {
    private CalculatorEngine.Result calculate(String id,String... values){
        return CalculatorEngine.calculate(id,values,10,10,0,1,true);
    }

    @Test public void matrixParserAcceptsRequestedCommaAndWhitespaceFormats(){
        assertMatrix(new double[][]{{1,2},{3,4}},CalculatorEngine.parseMatrix("1,2;3,4"));
        assertMatrix(new double[][]{{1,2},{3,4}},CalculatorEngine.parseMatrix("1, 2; 3, 4"));
        assertMatrix(new double[][]{{1,2},{3,4}},CalculatorEngine.parseMatrix("1 2; 3 4"));
        assertMatrix(new double[][]{{1,2,3},{4,5,6}},CalculatorEngine.parseMatrix("1,2,3;4,5,6"));
        assertMatrix(new double[][]{{-1.5,2.25},{3,-4}},CalculatorEngine.parseMatrix("-1.5, 2.25; 3, -4"));
    }

    private void assertMatrix(double[][] expected,double[][] actual){
        assertEquals(expected.length,actual.length);
        for(int i=0;i<expected.length;i++)assertArrayEquals(expected[i],actual[i],0.0);
    }

    @Test public void malformedMatricesHaveSpecificValidationMessages(){
        assertMatrixError("1,2;3","row 2");
        assertMatrixError("","Enter Matrix values");
        assertMatrixError("1,2;","empty row");
        assertMatrixError("1,,2;3,4,5","empty value");
        assertMatrixError("1,x;3,4","Invalid number");
        assertMatrixError("1 2,3;4 5,6","either commas or spaces");
    }

    private void assertMatrixError(String source,String message){
        try{CalculatorEngine.parseMatrix(source);fail("Expected matrix input to be rejected: "+source);}
        catch(IllegalArgumentException ex){assertTrue(ex.getMessage(),ex.getMessage().contains(message));}
    }

    @Test public void matrixOperationsPreserveShapesAndCheckDimensions(){
        assertEquals("19  22\n43  50\n",calculate("matrix","1,2;3,4","5,6;7,8","×").value);
        assertEquals("6  8\n10  12\n",calculate("matrix","1,2;3,4","5,6;7,8","+").value);
        assertEquals("-4  -4\n-4  -4\n",calculate("matrix","1,2;3,4","5,6;7,8","−").value);
        assertEquals("-2",calculate("matrix","1,2;3,4","","det").value);
        assertTrue(calculate("matrix","1,2,3;4,5,6","7,8;9,10;11,12","×").value.startsWith("58  64"));
        assertCalculationError("matrix","1,2;3,4","1,2;3,4;5,6","×","columns in Matrix A");
        assertCalculationError("matrix","1,2;3,4","1,2,3;4,5,6","+","dimensions must match");
        assertCalculationError("matrix","1,2;3,4;5,6","","det","square matrix");
    }

    @Test public void emiConvertsYearsToMonthsAndHandlesZeroAndPositiveRates(){
        String fiveYears=calculate("emi","1200","0","5","years").value;
        String sixtyMonths=calculate("emi","1200","0","60","months").value;
        assertEquals(fiveYears,sixtyMonths);
        assertTrue(fiveYears.startsWith("20\n"));
        assertTrue(calculate("emi","100000","12","12","months").value.replace(",","").startsWith("8884.88"));
        assertCalculationError("emi","100000","8","0","months","duration must be greater than zero");
        assertCalculationError("emi","100000","-1","12","months","cannot be negative");
    }

    @Test public void loanEligibilityConvertsYearsToMonthsAndHandlesZeroInterest(){
        String fiveYears=calculate("loan","50000","1000","0","5","40","years").value;
        String sixtyMonths=calculate("loan","50000","1000","0","60","40","months").value;
        assertEquals(fiveYears,sixtyMonths);
        assertTrue(fiveYears.replace(",","").contains("Estimated eligible loan amount: 1140000"));
        String withInterest=calculate("loan","50000","1000","12","5","40","years").value;
        assertTrue(withInterest.contains("Estimated eligible loan amount:"));
        assertCalculationError("loan","50000","1000","-2","5","40","years","cannot be negative");
        assertCalculationError("loan","50000","1000","8","-1","40","months","duration must be greater than zero");
    }

    @Test public void fixedAndRecurringDepositUseTheirDistinctMaturityFormulas(){
        assertTrue(calculate("fd_rd","1000","8","1","4","fd").value.replace(",","").contains("Maturity amount: 1082.43"));
        String recurring=calculate("fd_rd","100","12","1","12","rd").value;
        assertTrue(recurring.replace(",","").contains("Total deposits: 1200\n"));
        assertTrue(recurring.contains("Interest earned: 68.25"));
        assertTrue(recurring.replace(",","").contains("Maturity amount: 1268.25"));
        String noInterest=calculate("fd_rd","100","0","1","12","rd").value;
        assertTrue(noInterest.replace(",","").contains("Total deposits: 1200\n"));
        assertTrue(noInterest.contains("Interest earned: 0\n"));
        assertCalculationError("fd_rd","0","8","1","4","fd","Deposit amount and tenure");
        assertCalculationError("fd_rd","100","8","0.1","12","rd","whole number of monthly deposits");
    }

    @Test public void currencyUsesTargetUnitsPerSourceUnitAndHandlesSameCurrency(){
        CalculatorEngine.Result forward=CalculatorEngine.calculate("currency",new String[]{"100","0.0125"},10,10,0,1,true);
        CalculatorEngine.Result reverse=CalculatorEngine.calculate("currency",new String[]{"1.25","80"},10,10,1,0,true);
        assertTrue(forward.value.startsWith("1.25 USD"));
        assertTrue(reverse.value.startsWith("100 INR"));
        CalculatorEngine.Result same=CalculatorEngine.calculate("currency",new String[]{"100",""},10,10,0,0,true);
        assertTrue(same.value.startsWith("100 INR"));
        assertCalculationError("currency",new String[]{"-1","80"},0,1,"cannot be negative");
        assertCalculationError("currency",new String[]{"100","0"},0,1,"greater than zero");
        assertCalculationError("currency",new String[]{"abc","80"},0,1,"valid numbers");
    }

    @Test public void toolSortKeepsCategoriesOrderedAndSortsNamesBothWaysIncludingSearch(){
        assertSortedByCategory(ToolCatalog.all(false),false);
        assertSortedByCategory(ToolCatalog.all(true),true);
        assertSortedByCategory(ToolCatalog.search("calculator",false),false);
        assertSortedByCategory(ToolCatalog.search("calculator",true),true);
        List<ToolCatalog.Tool> asc=ToolCatalog.search("loan",false);
        List<ToolCatalog.Tool> desc=ToolCatalog.search("loan",true);
        assertEquals(asc.size(),desc.size());
        assertFalse(asc.isEmpty());
        for(ToolCatalog.Tool tool:asc)assertTrue(desc.stream().anyMatch(other->other.id.equals(tool.id)));
    }

    private void assertSortedByCategory(List<ToolCatalog.Tool> tools,boolean descending){
        int priorCategory=-1;String priorName=null;
        for(ToolCatalog.Tool tool:tools){
            int category=ToolCatalog.categories().indexOf(tool.category);
            assertTrue("category order regressed",category>=priorCategory);
            if(category==priorCategory&&priorName!=null){
                int comparison=tool.name.compareToIgnoreCase(priorName);
                assertTrue("tool name order is wrong in "+tool.category,descending?comparison<=0:comparison>=0);
            }
            priorCategory=category;priorName=tool.name;
        }
    }

    private void assertCalculationError(String id,String a,String b,String c,String expected){
        assertCalculationError(id,new String[]{a,b,c},0,0,expected);
    }
    private void assertCalculationError(String id,String a,String b,String c,String d,String expected){
        assertCalculationError(id,new String[]{a,b,c,d},0,0,expected);
    }
    private void assertCalculationError(String id,String a,String b,String c,String d,String e,String expected){
        assertCalculationError(id,new String[]{a,b,c,d,e},0,0,expected);
    }
    private void assertCalculationError(String id,String a,String b,String c,String d,String e,String f,String expected){
        assertCalculationError(id,new String[]{a,b,c,d,e,f},0,0,expected);
    }
    private void assertCalculationError(String id,String[] values,int from,int to,String expected){
        try{CalculatorEngine.calculate(id,values,10,10,from,to,true);fail("Expected calculation to be rejected: "+id);}
        catch(IllegalArgumentException ex){assertTrue(ex.getMessage(),ex.getMessage().toLowerCase().contains(expected.toLowerCase()));}
    }
}
